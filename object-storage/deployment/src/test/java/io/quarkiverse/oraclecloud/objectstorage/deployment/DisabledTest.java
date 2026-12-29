package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

class DisabledTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.object-storage.enabled", "false");

    @Inject
    Instance<ObjectStorageClient> client;

    @Test
    void startsWithoutAClient() {
        assertThat(client.isResolvable()).isFalse();
    }
}
