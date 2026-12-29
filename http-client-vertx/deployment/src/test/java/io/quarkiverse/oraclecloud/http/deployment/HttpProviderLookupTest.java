package io.quarkiverse.oraclecloud.http.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;

import io.quarkus.test.QuarkusExtensionTest;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;

/**
 * The client is built without a provider, so the SDK finds it with the service loader, both for the request and to read the
 * response.
 */
class HttpProviderLookupTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest().withEmptyApplication();

    @Inject
    Vertx vertx;

    @Test
    void usesTheVertxOfTheApplication() throws Exception {
        HttpServer server = vertx.createHttpServer()
                .requestHandler(request -> request.response().putHeader("Content-Type", "application/json").end("\"ns\""))
                .listen(0, "localhost").await();
        try (ObjectStorageClient client = ObjectStorageClient.builder().endpoint("http://localhost:" + server.actualPort())
                .build(authentication())) {
            assertThat(client.getNamespace(GetNamespaceRequest.builder().build()).getValue()).isEqualTo("ns");
        } finally {
            server.close().await();
        }
    }

    private static SimpleAuthenticationDetailsProvider authentication() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        String key = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        return SimpleAuthenticationDetailsProvider.builder().tenantId("tenancy").userId("user").fingerprint("00")
                .privateKeySupplier(() -> new ByteArrayInputStream(key.getBytes(StandardCharsets.US_ASCII)))
                .build();
    }
}
