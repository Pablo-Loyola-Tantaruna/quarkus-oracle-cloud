package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.GetNamespaceRequest;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * The other tests of this module configure credentials and check the region or the message, which shows that the emulator
 * is not used then.
 */
class DevServicesTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.devservices.memory-limit", "768M")
            .overrideConfigKey("quarkus.oracle-cloud.devservices.container-env.FLOCI_OCI_DEFAULT_NAMESPACE", "from-the-test");

    @Inject
    ObjectStorageClient client;

    @Test
    void usesTheEmulatorWithoutAnyConfiguration() {
        assertThat(client.getEndpoint()).startsWith("http://localhost:");
        assertThat(client.getNamespace(GetNamespaceRequest.builder().build()).getValue()).isEqualTo("from-the-test");
    }
}
