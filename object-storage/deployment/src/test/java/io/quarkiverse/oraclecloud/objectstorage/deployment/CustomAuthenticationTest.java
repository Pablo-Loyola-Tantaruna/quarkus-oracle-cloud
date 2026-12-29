package io.quarkiverse.oraclecloud.objectstorage.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimplePrivateKeySupplier;
import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * The message about the region shows that the bean of the application was used: without it the message would be about the
 * type, which is not set.
 */
class CustomAuthenticationTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClasses(CustomAuthentication.class, ApiKeyFiles.class))
            .overrideConfigKey("quarkus.oracle-cloud.auth.config-file.path", "does-not-exist")
            .assertException(e -> assertThat(e).hasStackTraceContaining("Set quarkus.oracle-cloud.region or "));

    @Inject
    ObjectStorageClient client;

    @Test
    void doesNotStart() {
        fail("The application started without a region");
    }

    @Singleton
    static class CustomAuthentication {

        @Produces
        @Singleton
        BasicAuthenticationDetailsProvider authentication() {
            return SimpleAuthenticationDetailsProvider.builder().tenantId("tenancy").userId("user").fingerprint("00")
                    .privateKeySupplier(new SimplePrivateKeySupplier(ApiKeyFiles.PRIVATE_KEY.toString())).build();
        }
    }
}
