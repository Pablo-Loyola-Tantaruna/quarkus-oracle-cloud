package io.quarkiverse.oraclecloud.queue.deployment;

import java.util.function.BooleanSupplier;

import io.quarkiverse.oraclecloud.queue.runtime.QueueBuildTimeConfig;

class QueueEnabled implements BooleanSupplier {

    private final QueueBuildTimeConfig config;

    QueueEnabled(QueueBuildTimeConfig config) {
        this.config = config;
    }

    @Override
    public boolean getAsBoolean() {
        return config.enabled();
    }
}
