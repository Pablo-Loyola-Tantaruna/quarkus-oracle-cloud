package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * Without this check the client would use the OCI config file of whoever runs the application.
 */
class MissingAuthenticationTypeTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.devservices.enabled", "false")
            .assertException(e -> assertThat(e).hasStackTraceContaining("quarkus.oracle-cloud.auth.type is required"));

    @Inject
    ObjectStorageClient client;

    @Test
    void doesNotStart() {
        fail("The application must not start");
    }
}
