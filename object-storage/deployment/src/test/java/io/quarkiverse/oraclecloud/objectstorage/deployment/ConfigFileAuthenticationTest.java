package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class ConfigFileAuthenticationTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClass(ApiKeyFiles.class))
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "config-file")
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.path", ApiKeyFiles.CONFIG_FILE.toString())
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.profile", "EXAMPLE");

    @Inject
    ObjectStorageClient client;

    @Test
    void usesTheRegionOfTheProfile() {
        assertThat(client.getResolvedEndpoint(Map.of())).isEqualTo("https://objectstorage.eu-frankfurt-1.oraclecloud.com");
    }
}
