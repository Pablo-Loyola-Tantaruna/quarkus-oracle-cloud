package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class MissingConfigFileTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "config-file")
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.path", "does-not-exist")
            .assertException(e -> assertThat(e).hasStackTraceContaining("OCI config file does-not-exist cannot be used")
                    .hasStackTraceContaining("Check quarkus.oracle-cloud.auth.config-file.path"));

    @Inject
    ObjectStorageClient client;

    @Test
    void doesNotStart() {
        fail("The application started without a config file");
    }
}
