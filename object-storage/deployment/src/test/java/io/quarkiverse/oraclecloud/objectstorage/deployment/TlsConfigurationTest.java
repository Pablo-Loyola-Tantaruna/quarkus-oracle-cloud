package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;

import io.quarkus.test.QuarkusExtensionTest;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.net.PemKeyCertOptions;

/**
 * The certificate of the server is only trusted because of the TLS configuration.
 */
class TlsConfigurationTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClasses(ApiKeyFiles.class, Certificates.class, FreePort.class))
            .overrideConfigKey("service.port", String.valueOf(FreePort.find()))
            .overrideConfigKey("quarkus.oracle-cloud.object-storage.endpoint-override", "https://localhost:${service.port}")
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "config-file")
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.path", ApiKeyFiles.CONFIG_FILE.toString())
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.profile", "EXAMPLE")
            .overrideConfigKey("quarkus.oracle-cloud.tls-configuration-name", "company")
            .overrideConfigKey("quarkus.tls.company.trust-store.pem.certs", Certificates.AUTHORITY);

    @Inject
    Vertx vertx;

    @Inject
    ObjectStorageClient client;

    @ConfigProperty(name = "service.port")
    int port;

    @Test
    void trustsTheCertificateAuthorityOfTheTlsConfiguration() {
        HttpServerOptions options = new HttpServerOptions().setSsl(true).setKeyCertOptions(new PemKeyCertOptions()
                .setKeyPath(Certificates.KEY).setCertPath(Certificates.CERTIFICATE));
        HttpServer server = vertx.createHttpServer(options)
                .requestHandler(request -> request.response().putHeader("Content-Type", "application/json").end("\"ns\""))
                .listen(port, "localhost").await();
        try {
            assertThat(client.getNamespace(GetNamespaceRequest.builder().build()).getValue()).isEqualTo("ns");
        } finally {
            server.close().await();
        }
    }
}
