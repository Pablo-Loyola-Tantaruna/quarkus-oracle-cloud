package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimplePrivateKeySupplier;
import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * An application that builds the client itself starts without the settings of the extension.
 */
class CustomClientTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClasses(CustomClient.class, ApiKeyFiles.class))
            .overrideConfigKey("quarkus.devservices.enabled", "false");

    @Inject
    ObjectStorageClient client;

    @Test
    void usesTheClientOfTheApplication() {
        assertThat(client.getEndpoint()).isEqualTo("http://custom.example");
    }

    @Singleton
    static class CustomClient {

        @Produces
        @Singleton
        ObjectStorageClient client() {
            return ObjectStorageClient.builder().endpoint("http://custom.example")
                    .build(SimpleAuthenticationDetailsProvider.builder().tenantId("tenancy").userId("user").fingerprint("00")
                            .privateKeySupplier(new SimplePrivateKeySupplier(ApiKeyFiles.PRIVATE_KEY.toString())).build());
        }
    }
}
