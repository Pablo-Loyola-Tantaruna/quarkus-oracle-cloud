package io.quarkiverse.oraclecloud.secrets.deployment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * The credentials provider is always there, and it must not ask for settings before something needs a password.
 */
class NoPasswordNeededTest {

    @RegisterExtension
    static final QuarkusExtensionTest APPLICATION = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.devservices.enabled", "false");

    @Test
    void startsWithoutAnyConfiguration() {
    }
}
