package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class MissingSettingTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClass(ApiKeyFiles.class))
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "api-key")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.private-key-file", ApiKeyFiles.PRIVATE_KEY.toString())
            .assertException(e -> assertThat(e).hasStackTraceContaining(
                    "quarkus.oracle-cloud.auth.api-key.tenant-id is required when quarkus.oracle-cloud.auth.type is api-key"));

    @Inject
    ObjectStorageClient client;

    @Test
    void doesNotStart() {
        fail("The application started without a tenancy");
    }
}
