package io.quarkiverse.oraclecloud.secrets.deployment;

import java.util.function.BooleanSupplier;

import io.quarkiverse.oraclecloud.secrets.runtime.SecretsBuildTimeConfig;

class SecretsEnabled implements BooleanSupplier {

    private final SecretsBuildTimeConfig config;

    SecretsEnabled(SecretsBuildTimeConfig config) {
        this.config = config;
    }

    @Override
    public boolean getAsBoolean() {
        return config.enabled();
    }
}
