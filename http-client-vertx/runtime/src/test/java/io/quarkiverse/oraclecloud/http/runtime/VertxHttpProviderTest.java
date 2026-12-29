package io.quarkiverse.oraclecloud.http.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import com.oracle.bmc.ClientConfiguration;
import com.oracle.bmc.http.client.ProxyConfiguration;
import com.oracle.bmc.http.client.StandardClientProperties;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageAsyncClient;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.model.CreateBucketDetails;
import com.oracle.bmc.objectstorage.requests.CreateBucketRequest;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import com.oracle.bmc.objectstorage.responses.PutObjectResponse;
import com.oracle.bmc.responses.AsyncHandler;
import com.oracle.bmc.retrier.RetryConfiguration;
import com.oracle.bmc.waiter.FixedTimeDelayStrategy;
import com.oracle.bmc.waiter.MaxAttemptsTerminationStrategy;

import io.smallrye.certs.CertificateGenerator;
import io.smallrye.certs.CertificateRequest;
import io.smallrye.certs.Format;
import io.vertx.core.Context;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.ThreadingModel;
import io.vertx.core.VerticleBase;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.PfxOptions;

@Timeout(120)
class VertxHttpProviderTest {

    private static final long MEGABYTE = 1024 * 1024;

    private static Vertx vertx;
    private static OciSigner signer;

    private final BlockingQueue<ReceivedRequest> received = new LinkedBlockingQueue<>();
    private Vertx serverVertx;

    @BeforeAll
    static void startVertx() throws Exception {
        vertx = Vertx.vertx();
        signer = new OciSigner();
    }

    @AfterAll
    static void stopVertx() {
        vertx.close().await();
    }

    @BeforeEach
    void startServerVertx() {
        serverVertx = Vertx.vertx();
    }

    @AfterEach
    void stopServerVertx() {
        serverVertx.close().await();
    }

    @Test
    void sendsWhatTheSdkSigned() throws Exception {
        String endpoint = serve(request -> respondJson(request, 200, "{\"name\":\"photos\",\"objects\":[]}"));
        try (ObjectStorageClient client = client(endpoint)) {
            String name = client.createBucket(CreateBucketRequest.builder().namespaceName("ns")
                    .createBucketDetails(CreateBucketDetails.builder().name("photos").compartmentId("São Paulo").build())
                    .build()).getBucket().getName();
            assertThat(name).isEqualTo("photos");

            client.listObjects(ListObjectsRequest.builder().namespaceName("ns").bucketName("photos")
                    .prefix("a b&c=d/e+f%ü").build());
        }

        ReceivedRequest create = received.take();
        assertThat(signer.verify(create)).contains("date", "(request-target)", "host", "content-length", "content-type",
                "x-content-sha256");
        assertThat(create.headers().get("x-content-sha256")).isEqualTo(OciSigner.sha256(create.body()));
        assertThat(create.headers().getAll("content-length")).containsExactly(String.valueOf(create.body().length));
        assertThat("http://" + create.headers().get("host")).isEqualTo(endpoint);

        ReceivedRequest list = received.take();
        signer.verify(list);
        assertThat(list.uri()).isEqualTo("/n/ns/b/photos/o?prefix=a%20b%26c%3Dd%2Fe%2Bf%25%C3%BC");
        assertThat(list.headers().contains("content-length")).isFalse();
    }

    @Test
    void encodesTheNameOfAnObject() throws Exception {
        String endpoint = serve(request -> request.response().setStatusCode(204).end());
        try (ObjectStorageClient client = client(endpoint)) {
            client.deleteObject(DeleteObjectRequest.builder().namespaceName("ns").bucketName("photos")
                    .objectName("/2026/a b?#[1]%20ü.jpg").build());
        }
        ReceivedRequest delete = received.take();
        signer.verify(delete);
        assertThat(delete.uri()).isEqualTo("/n/ns/b/photos/o/%2F2026%2Fa%20b%3F%23%5B1%5D%2520%C3%BC.jpg");
    }

    /**
     * The body is twice the size of the heap that this module gives to its tests.
     */
    @Test
    void streamsABodyLargerThanTheHeap() throws Exception {
        long size = 512 * MEGABYTE;
        assertThat(Runtime.getRuntime().maxMemory()).isLessThan(size);
        AtomicLong uploaded = new AtomicLong();
        String endpoint = listen(new HttpServerOptions(), request -> {
            if ("GET".equals(request.method().name())) {
                request.response().putHeader("Content-Length", String.valueOf(size));
                writePattern(request, new PatternInputStream(size));
                return;
            }
            request.handler(chunk -> {
                for (int i = 0; i < chunk.length(); i++) {
                    if (chunk.getByte(i) == PatternInputStream.at(uploaded.get())) {
                        uploaded.incrementAndGet();
                    }
                }
            });
            request.endHandler(ignored -> request.response().end());
        });
        try (ObjectStorageClient client = client(endpoint)) {
            client.putObject(put(new PatternInputStream(size), size).build());
            assertThat(uploaded).hasValue(size);

            try (InputStream content = client.getObject(get()).getInputStream()) {
                assertThat(PatternInputStream.countMatching(content)).isEqualTo(size);
            }
        }
    }

    @Test
    void readsAndSignsOutsideOfTheEventLoop() throws Exception {
        String endpoint = serve(request -> request.response().end());
        CompletableFuture<Boolean> bodyReadOnEventLoop = new CompletableFuture<>();
        CompletableFuture<Boolean> handledOnEventLoop = new CompletableFuture<>();
        InputStream body = new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public synchronized int read(byte[] target, int offset, int length) {
                bodyReadOnEventLoop.complete(Context.isOnEventLoopThread());
                return super.read(target, offset, length);
            }
        };
        try (ObjectStorageAsyncClient client = ObjectStorageAsyncClient.builder().httpProvider(new VertxHttpProvider(vertx))
                .endpoint(endpoint).build(signer.authentication())) {
            vertx.runOnContext(ignored -> client.putObject(put(body, 7L).build(), new AsyncHandler<>() {
                @Override
                public void onSuccess(PutObjectRequest request, PutObjectResponse response) {
                    handledOnEventLoop.complete(Context.isOnEventLoopThread());
                }

                @Override
                public void onError(PutObjectRequest request, Throwable error) {
                    handledOnEventLoop.completeExceptionally(error);
                }
            }));
            assertThat(handledOnEventLoop.get(30, TimeUnit.SECONDS)).isFalse();
            assertThat(bodyReadOnEventLoop.get()).isFalse();
        }
        assertThat(received.take().body()).asString().isEqualTo("content");
    }

    @Test
    void refusesABlockingCallOnTheEventLoop() {
        CompletableFuture<Object> result = new CompletableFuture<>();
        try (ObjectStorageClient client = client("http://localhost:1")) {
            vertx.runOnContext(ignored -> {
                try {
                    result.complete(client.getNamespace(GetNamespaceRequest.builder().build()));
                } catch (RuntimeException e) {
                    result.completeExceptionally(e);
                }
            });
            assertThatThrownBy(() -> result.get(30, TimeUnit.SECONDS)).hasMessageContaining("@Blocking");
        }
    }

    @Test
    void rewindsTheBodyForARetry() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        String endpoint = serve(request -> request.response().setStatusCode(attempts.incrementAndGet() == 1 ? 503 : 200).end());
        byte[] content = new PatternInputStream(200_000).readAllBytes();
        try (ObjectStorageClient client = client(endpoint)) {
            client.putObject(put(new ByteArrayInputStream(content), (long) content.length)
                    .retryConfiguration(RetryConfiguration.builder()
                            .terminationStrategy(new MaxAttemptsTerminationStrategy(2))
                            .delayStrategy(new FixedTimeDelayStrategy(1)).build())
                    .build());
        }
        assertThat(received.take().body()).isEqualTo(content);
        assertThat(received.take().body()).isEqualTo(content);
    }

    @Test
    void doesNotUploadTheBodyOfARefusedRequest() throws Exception {
        String endpoint = listen(new HttpServerOptions(),
                request -> respondJson(request, 401, "{\"code\":\"NotAuthenticated\",\"message\":\"no\"}"));
        AtomicLong read = new AtomicLong();
        InputStream body = new PatternInputStream(1024 * MEGABYTE) {
            @Override
            public int read(byte[] target, int offset, int length) {
                int count = super.read(target, offset, length);
                read.addAndGet(count);
                return count;
            }
        };
        try (ObjectStorageClient client = client(endpoint)) {
            assertThatThrownBy(() -> client.putObject(put(body, 1024 * MEGABYTE).build()))
                    .isInstanceOfSatisfying(BmcException.class, e -> {
                        assertThat(e.getStatusCode()).isEqualTo(401);
                        assertThat(e.getServiceCode()).isEqualTo("NotAuthenticated");
                    });
        }
        assertThat(read).hasValue(0);
    }

    @Test
    void failsWhenTheServerDoesNotAnswer() throws Exception {
        String endpoint = listen(new HttpServerOptions(), request -> {
        });
        try (ObjectStorageClient client = client(endpoint)) {
            assertThatThrownBy(() -> client.getNamespace(GetNamespaceRequest.builder().build()))
                    .isInstanceOf(BmcException.class).hasRootCauseInstanceOf(SocketTimeoutException.class);
            assertThatThrownBy(() -> client.putObject(put(new PatternInputStream(200 * MEGABYTE), 200 * MEGABYTE).build()))
                    .isInstanceOf(BmcException.class).hasRootCauseInstanceOf(SocketTimeoutException.class);
        }
        try (ObjectStorageClient client = client("http://localhost:1")) {
            assertThatThrownBy(() -> client.getNamespace(GetNamespaceRequest.builder().build()))
                    .isInstanceOf(BmcException.class).hasRootCauseInstanceOf(ConnectException.class);
        }
    }

    @Test
    void reportsAResponseThatEndsTooEarly() throws Exception {
        String endpoint = listen(new HttpServerOptions(), request -> request.response().putHeader("Content-Length", "1000")
                .write(Buffer.buffer("part")).onComplete(ignored -> request.connection().close()));
        try (ObjectStorageClient client = client(endpoint);
                InputStream content = client.getObject(get()).getInputStream()) {
            assertThatThrownBy(content::readAllBytes).isInstanceOf(IOException.class);
        }
    }

    /**
     * The pool has a single connection, so every request that keeps it would make the next one fail.
     */
    @Test
    void returnsTheConnection() throws Exception {
        String endpoint = listen(new HttpServerOptions(), request -> {
            if (request.uri().endsWith("/large")) {
                request.response().putHeader("Content-Length", String.valueOf(100 * MEGABYTE));
                writePattern(request, new PatternInputStream(100 * MEGABYTE));
            } else if ("DELETE".equals(request.method().name())) {
                request.response().end("ignored by the SDK");
            } else {
                respondJson(request, 404, "not JSON");
            }
        });
        try (ObjectStorageClient client = ObjectStorageClient.builder().httpProvider(new VertxHttpProvider(vertx))
                .configuration(configuration().maxAsyncThreads(1).build()).endpoint(endpoint).build(signer.authentication())) {
            for (int i = 0; i < 3; i++) {
                InputStream abandoned = client.getObject(GetObjectRequest.builder().namespaceName("ns").bucketName("photos")
                        .objectName("large").build()).getInputStream();
                assertThat(abandoned.read()).isEqualTo(PatternInputStream.at(0));
                abandoned.close();
                client.deleteObject(DeleteObjectRequest.builder().namespaceName("ns").bucketName("photos").objectName("a")
                        .build());
                assertThatThrownBy(() -> client.getNamespace(GetNamespaceRequest.builder().build()))
                        .isInstanceOf(BmcException.class).hasMessageContaining("not JSON");
            }
        }
    }

    @Test
    void returnsTheConnectionOfAnInterruptedCall() throws Exception {
        CompletableFuture<HttpServerRequest> pending = new CompletableFuture<>();
        String endpoint = listen(new HttpServerOptions(), request -> {
            if (!pending.complete(request)) {
                request.response().end();
            }
        });
        ClientConfiguration oneConnection = configuration().connectionTimeoutMillis(20_000).maxAsyncThreads(1).build();
        try (ObjectStorageClient client = ObjectStorageClient.builder().httpProvider(new VertxHttpProvider(vertx))
                .configuration(oneConnection).endpoint(endpoint).build(signer.authentication())) {
            Thread caller = Thread.ofPlatform().start(() -> assertThatThrownBy(() -> client.getObject(get())));
            HttpServerRequest request = pending.get(30, TimeUnit.SECONDS);
            caller.interrupt();
            caller.join();
            request.response().putHeader("Content-Length", String.valueOf(50 * MEGABYTE));
            writePattern(request, new PatternInputStream(50 * MEGABYTE));

            client.deleteObject(DeleteObjectRequest.builder().namespaceName("ns").bucketName("photos").objectName("a").build());
        }
    }

    @Test
    void timesOutOnAWorkerContext() {
        String endpoint = listen(new HttpServerOptions(), request -> {
        });
        try (ObjectStorageClient client = client(endpoint)) {
            Future<String> call = vertx.deployVerticle(() -> new VerticleBase() {
                @Override
                public Future<?> start() {
                    client.putObject(put(new PatternInputStream(200 * MEGABYTE), 200 * MEGABYTE).build());
                    return Future.succeededFuture();
                }
            }, new DeploymentOptions().setThreadingModel(ThreadingModel.WORKER));
            assertThatThrownBy(() -> call.await(30, TimeUnit.SECONDS)).isInstanceOf(BmcException.class)
                    .hasRootCauseInstanceOf(SocketTimeoutException.class);
        }
    }

    @Test
    void sendsTheRequestsThroughAProxy() throws Exception {
        URI proxy = URI.create(serve(request -> respondJson(request, 200, "\"ns\"")));
        ProxyConfiguration configuration = ProxyConfiguration.builder()
                .proxy(new Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved(proxy.getHost(), proxy.getPort())))
                .username("user").password("secret".toCharArray()).build();
        try (ObjectStorageClient client = ObjectStorageClient.builder().httpProvider(new VertxHttpProvider(vertx))
                .configuration(configuration().build())
                .additionalClientConfigurator(builder -> builder.property(StandardClientProperties.PROXY, configuration))
                .endpoint("http://objectstorage.example.test").build(signer.authentication())) {
            assertThat(client.getNamespace(GetNamespaceRequest.builder().build()).getValue()).isEqualTo("ns");
        }
        ReceivedRequest request = received.take();
        assertThat(request.uri()).isEqualTo("http://objectstorage.example.test/n");
        assertThat(request.headers().get("Proxy-Authorization")).isEqualTo("Basic dXNlcjpzZWNyZXQ=");
    }

    @Test
    void trustsOnlyTheGivenStoreAndTheRightHost(@TempDir Path certificates) throws Exception {
        CertificateGenerator generator = new CertificateGenerator(certificates, true);
        generator.generate(certificate("right-host").withCN("localhost"));
        generator.generate(certificate("wrong-host").withCN("example.test").withSubjectAlternativeName("DNS:example.test"));
        GetNamespaceRequest request = GetNamespaceRequest.builder().build();

        String rightHost = serveTls(certificates, "right-host");
        try (ObjectStorageClient client = client(rightHost, trustStore(certificates, "right-host"))) {
            assertThat(client.getNamespace(request).getValue()).isEqualTo("ns");
        }
        try (ObjectStorageClient client = client(rightHost)) {
            assertThatThrownBy(() -> client.getNamespace(request)).isInstanceOf(BmcException.class)
                    .hasStackTraceContaining("unable to find valid certification path");
        }
        try (ObjectStorageClient client = client(serveTls(certificates, "wrong-host"),
                trustStore(certificates, "wrong-host"))) {
            assertThatThrownBy(() -> client.getNamespace(request)).isInstanceOf(BmcException.class)
                    .hasStackTraceContaining("localhost");
        }
    }

    private static CertificateRequest certificate(String name) {
        return new CertificateRequest().withName(name).withPassword("password").withFormat(Format.PKCS12);
    }

    private String serveTls(Path certificates, String name) {
        String keyStore = certificates.resolve(name + "-keystore.p12").toString();
        return listen(new HttpServerOptions().setSsl(true)
                .setKeyCertOptions(new PfxOptions().setPath(keyStore).setPassword("password")),
                request -> respondJson(request, 200, "\"ns\""));
    }

    private static KeyStore trustStore(Path certificates, String name) throws Exception {
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (InputStream content = Files.newInputStream(certificates.resolve(name + "-truststore.p12"))) {
            trustStore.load(content, "password".toCharArray());
        }
        return trustStore;
    }

    private static ObjectStorageClient client(String endpoint) {
        return ObjectStorageClient.builder().httpProvider(new VertxHttpProvider(vertx)).configuration(configuration().build())
                .endpoint(endpoint).build(signer.authentication());
    }

    private static ObjectStorageClient client(String endpoint, KeyStore trustStore) {
        return ObjectStorageClient.builder().httpProvider(new VertxHttpProvider(vertx)).configuration(configuration().build())
                .additionalClientConfigurator(builder -> builder.property(StandardClientProperties.TRUST_STORE, trustStore))
                .endpoint(endpoint).build(signer.authentication());
    }

    private static ClientConfiguration.ClientConfigurationBuilder configuration() {
        return ClientConfiguration.builder().connectionTimeoutMillis(2000)
                .readTimeoutMillis((int) Duration.ofSeconds(2).toMillis())
                .retryConfiguration(RetryConfiguration.NO_RETRY_CONFIGURATION);
    }

    private static PutObjectRequest.Builder put(InputStream body, long length) {
        return PutObjectRequest.builder().namespaceName("ns").bucketName("photos").objectName("a").contentLength(length)
                .putObjectBody(body);
    }

    private static GetObjectRequest get() {
        return GetObjectRequest.builder().namespaceName("ns").bucketName("photos").objectName("a").build();
    }

    /**
     * Starts a server that keeps every request before it responds.
     */
    private String serve(Handler<HttpServerRequest> responder) {
        return listen(new HttpServerOptions(), request -> request.body().onSuccess(body -> {
            received.add(ReceivedRequest.of(request, body.getBytes()));
            responder.handle(request);
        }));
    }

    private String listen(HttpServerOptions options, Handler<HttpServerRequest> handler) {
        int port = serverVertx.createHttpServer(options).requestHandler(handler).listen(0, "localhost").await().actualPort();
        return (options.isSsl() ? "https" : "http") + "://localhost:" + port;
    }

    private static void respondJson(HttpServerRequest request, int status, String body) {
        request.response().setStatusCode(status).putHeader("Content-Type", "application/json").end(body);
    }

    private static void writePattern(HttpServerRequest request, PatternInputStream content) {
        byte[] chunk = new byte[64 * 1024];
        int count = content.read(chunk, 0, chunk.length);
        if (count < 0) {
            request.response().end();
        } else {
            request.response().write(Buffer.buffer(count).appendBytes(chunk, 0, count))
                    .onSuccess(ignored -> writePattern(request, content));
        }
    }
}
