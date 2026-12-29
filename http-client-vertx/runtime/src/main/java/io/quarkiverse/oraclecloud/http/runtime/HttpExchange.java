package io.quarkiverse.oraclecloud.http.runtime;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

import com.oracle.bmc.http.client.HttpResponse;

import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpClientRequest;
import io.vertx.core.http.HttpClientResponse;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.http.RequestOptions;
import io.vertx.core.internal.ContextInternal;

/**
 * Sends one request. The handlers run on an event loop and never read the body of the request or complete the result
 * there: both happen on the executor.
 */
class HttpExchange {

    private static final long CONTINUE_TIMEOUT_MILLIS = 1000;

    private final VertxHttpClient client;
    private final VertxHttpRequest source;
    private final Executor executor;
    private final CompletableFuture<HttpResponse> result;
    private final ContextInternal context;
    private final Deadline deadline;
    private final AtomicBoolean settled = new AtomicBoolean();
    private volatile HttpClientRequest request;
    private volatile RequestBodySender sender;

    HttpExchange(VertxHttpClient client, VertxHttpRequest source, Executor executor, CompletableFuture<HttpResponse> result) {
        this.client = client;
        this.source = source;
        this.executor = executor;
        this.result = result;
        this.context = client.eventLoopContext();
        this.deadline = new Deadline(context, client.readTimeout, this::fail);
    }

    void start() {
        RequestOptions options = options();
        context.runOnContext(ignored -> {
            try {
                client.client.request(options).onComplete(this::send, this::fail);
            } catch (RuntimeException e) {
                fail(e);
            }
        });
    }

    private RequestOptions options() {
        URI uri = source.uri();
        if (uri.getHost() == null || uri.getScheme() == null) {
            throw new IllegalArgumentException("The endpoint " + uri + " needs a scheme (http or https) and a host");
        }
        boolean ssl = "https".equalsIgnoreCase(uri.getScheme());
        int defaultPort = ssl ? 443 : 80;
        String path = uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        RequestOptions options = new RequestOptions()
                .setMethod(HttpMethod.valueOf(source.method().name()))
                .setSsl(ssl)
                .setHost(uri.getHost().replaceAll("^\\[|]$", ""))
                .setPort(uri.getPort() == -1 ? defaultPort : uri.getPort())
                .setURI(uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery())
                .setConnectTimeout(client.connectTimeout.toMillis());
        for (Map.Entry<String, List<String>> header : source.headers().entrySet()) {
            header.getValue().forEach(value -> options.addHeader(header.getKey(), value));
        }
        return options;
    }

    private void send(HttpClientRequest request) {
        this.request = request;
        request.exceptionHandler(this::fail);
        request.response().onComplete(this::receive, this::fail);
        try {
            if (source.body() instanceof InputStream stream) {
                sendStream(request, stream);
            } else {
                sendBuffer(request, source.body() == null ? Buffer.buffer()
                        : Buffer.buffer(((String) source.body()).getBytes(StandardCharsets.UTF_8)));
            }
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    private void sendBuffer(HttpClientRequest request, Buffer body) {
        deadline.arm();
        boolean carriesBody = switch (source.method()) {
            case POST, PUT, PATCH -> true;
            case GET, HEAD, DELETE -> false;
        };
        if (carriesBody || body.length() > 0) {
            request.end(body);
        } else {
            request.end();
        }
    }

    /**
     * Waits for the server to accept the headers when the SDK asks for it, so a request that is refused does not upload
     * its body. A server may ignore the header, which is why the body is sent after a while anyway.
     */
    private void sendStream(HttpClientRequest request, InputStream stream) {
        long length = contentLength();
        if (length != VertxHttpRequest.UNKNOWN_LENGTH) {
            request.putHeader("Content-Length", Long.toString(length));
        }
        RequestBodySender sender = new RequestBodySender(request, stream, length, executor, deadline, this::fail);
        this.sender = sender;
        if ("100-continue".equalsIgnoreCase(request.headers().get("Expect")) && length != 0) {
            long timer = client.vertx.setTimer(CONTINUE_TIMEOUT_MILLIS, ignored -> sender.start());
            request.continueHandler(ignored -> {
                client.vertx.cancelTimer(timer);
                sender.start();
            });
            request.sendHead();
        } else {
            sender.start();
        }
    }

    private long contentLength() {
        List<String> header = source.headers().get("Content-Length");
        return header == null || header.isEmpty() ? source.bodyLength() : Long.parseLong(header.get(0));
    }

    private void receive(HttpClientResponse response) {
        deadline.disarm();
        ResponseBody body = new ResponseBody(context, response, client.readTimeout, executor);
        if (!settled.compareAndSet(false, true)) {
            body.abort();
            return;
        }
        RequestBodySender sender = this.sender;
        if (sender != null && !sender.isComplete()) {
            body.onEnd(() -> request.reset());
        }
        stopReading().thenRun(() -> {
            body.awaitClaim();
            executor.execute(() -> result.complete(new VertxHttpResponse(response, body)));
        });
    }

    private void fail(Throwable cause) {
        if (!settled.compareAndSet(false, true)) {
            return;
        }
        deadline.disarm();
        HttpClientRequest request = this.request;
        if (request != null) {
            request.reset();
        }
        stopReading().thenRun(
                () -> executor.execute(() -> result.completeExceptionally(HttpProcessingException.of(cause))));
    }

    /**
     * The SDK rewinds the body to retry a request, so the result must not be available while the body is still being read.
     */
    private CompletionStage<Void> stopReading() {
        RequestBodySender sender = this.sender;
        return sender == null ? CompletableFuture.completedFuture(null) : sender.stop();
    }
}
