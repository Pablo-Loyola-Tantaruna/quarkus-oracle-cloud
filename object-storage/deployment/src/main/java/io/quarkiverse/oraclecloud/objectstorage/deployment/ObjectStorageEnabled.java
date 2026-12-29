package io.quarkiverse.oraclecloud.objectstorage.deployment;

import java.util.function.BooleanSupplier;

import io.quarkiverse.oraclecloud.objectstorage.runtime.ObjectStorageBuildTimeConfig;

class ObjectStorageEnabled implements BooleanSupplier {

    private final ObjectStorageBuildTimeConfig config;

    ObjectStorageEnabled(ObjectStorageBuildTimeConfig config) {
        this.config = config;
    }

    @Override
    public boolean getAsBoolean() {
        return config.enabled();
    }
}
