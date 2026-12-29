package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * An application in a container reaches the emulator with its name and port in the network of the containers.
 */
class SharedNetworkTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.devservices.launch-on-shared-network", "true")
            .overrideConfigKey("quarkus.oracle-cloud.devservices.memory-limit", "768M");

    @Inject
    ObjectStorageClient client;

    @Test
    void usesTheNameOfTheContainer() {
        assertThat(client.getEndpoint()).matches("http://oracle-cloud-\\w+:4599");
    }
}
