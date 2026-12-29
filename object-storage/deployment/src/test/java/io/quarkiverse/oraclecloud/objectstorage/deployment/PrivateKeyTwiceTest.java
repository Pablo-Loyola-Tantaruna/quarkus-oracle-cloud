package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class PrivateKeyTwiceTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClass(ApiKeyFiles.class))
            .overrideConfigKey("quarkus.oracle-cloud.auth.type", "api-key")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.tenant-id", "ocid1.tenancy.oc1..test")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.user-id", "ocid1.user.oc1..test")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.fingerprint", "00:11")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.private-key", "a key")
            .overrideConfigKey("quarkus.oracle-cloud.auth.api-key.private-key-file", ApiKeyFiles.PRIVATE_KEY.toString())
            .assertException(e -> assertThat(e).hasStackTraceContaining("Set either "
                    + "quarkus.oracle-cloud.auth.api-key.private-key or quarkus.oracle-cloud.auth.api-key.private-key-file"));

    @Inject
    ObjectStorageClient client;

    @Test
    void doesNotStart() {
        fail("The application started with two private keys");
    }
}
