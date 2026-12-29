package io.quarkiverse.oraclecloud.queue.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.InputStream;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.queue.QueueClient;

import io.quarkus.test.QuarkusExtensionTest;

class MissingMessagesEndpointTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> archive.addClass(CustomAuthentication.class))
            .overrideConfigKey("quarkus.devservices.enabled", "false")
            .overrideConfigKey("quarkus.oracle-cloud.region", "sa-saopaulo-1")
            .assertException(e -> assertThat(e).hasStackTraceContaining("Set quarkus.oracle-cloud.queue.messages-endpoint"));

    @Inject
    QueueClient client;

    @Test
    void doesNotSendMessagesToTheRegion() {
        fail("The application started without a messages endpoint");
    }

    @Singleton
    static class CustomAuthentication {

        @Produces
        @Singleton
        BasicAuthenticationDetailsProvider authentication() {
            return SimpleAuthenticationDetailsProvider.builder().tenantId("tenancy").userId("user").fingerprint("00")
                    .privateKeySupplier(InputStream::nullInputStream).build();
        }
    }
}
