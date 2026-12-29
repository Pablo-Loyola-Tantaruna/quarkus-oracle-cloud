package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;

import io.quarkus.test.QuarkusExtensionTest;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;

class ProxyConfigurationTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClasses(ApiKeyFiles.class, FreePort.class))
            .overrideConfigKey("quarkus.oracle-cloud.object-storage.endpoint-override", "http://object-storage.invalid")
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "config-file")
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.path", ApiKeyFiles.CONFIG_FILE.toString())
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.profile", "EXAMPLE")
            .overrideConfigKey("quarkus.oracle-cloud.proxy-configuration-name", "company")
            .overrideConfigKey("quarkus.proxy.company.host", "localhost")
            .overrideConfigKey("quarkus.proxy.company.port", String.valueOf(FreePort.find()));

    @Inject
    Vertx vertx;

    @Inject
    ObjectStorageClient client;

    @ConfigProperty(name = "quarkus.proxy.company.port")
    int port;

    @Test
    void sendsTheRequestsThroughTheProxy() {
        AtomicReference<String> target = new AtomicReference<>();
        HttpServer proxy = vertx.createHttpServer().requestHandler(request -> {
            target.set(request.uri());
            request.response().putHeader("Content-Type", "application/json").end("\"ns\"");
        }).listen(port, "localhost").await();
        try {
            assertThat(client.getNamespace(GetNamespaceRequest.builder().build()).getValue()).isEqualTo("ns");
            assertThat(target.get()).startsWith("http://object-storage.invalid/");
        } finally {
            proxy.close().await();
        }
    }
}
