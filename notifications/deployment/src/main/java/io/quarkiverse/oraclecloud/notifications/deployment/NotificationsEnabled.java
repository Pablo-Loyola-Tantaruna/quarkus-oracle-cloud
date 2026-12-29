package io.quarkiverse.oraclecloud.notifications.deployment;

import java.util.function.BooleanSupplier;

import io.quarkiverse.oraclecloud.notifications.runtime.NotificationsBuildTimeConfig;

class NotificationsEnabled implements BooleanSupplier {

    private final NotificationsBuildTimeConfig config;

    NotificationsEnabled(NotificationsBuildTimeConfig config) {
        this.config = config;
    }

    @Override
    public boolean getAsBoolean() {
        return config.enabled();
    }
}
