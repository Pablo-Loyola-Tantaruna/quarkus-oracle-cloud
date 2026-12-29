package io.quarkiverse.oraclecloud.notifications.runtime;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.oracle-cloud.notifications")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface NotificationsBuildTimeConfig {

    /**
     * Whether the application gets the clients for Notifications.
     */
    @WithDefault("true")
    boolean enabled();
}
