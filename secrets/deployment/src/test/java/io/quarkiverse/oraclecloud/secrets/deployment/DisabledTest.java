package io.quarkiverse.oraclecloud.secrets.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.oracle.bmc.secrets.SecretsClient;

import io.quarkus.test.QuarkusExtensionTest;

class DisabledTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.oracle-cloud.secrets.enabled", "false");

    @Inject
    Instance<SecretsClient> client;

    @Test
    void startsWithoutAClient() {
        assertThat(client.isResolvable()).isFalse();
    }
}
