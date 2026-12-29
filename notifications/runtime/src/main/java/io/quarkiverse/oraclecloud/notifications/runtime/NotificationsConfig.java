package io.quarkiverse.oraclecloud.notifications.runtime;

import java.net.URI;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "quarkus.oracle-cloud.notifications")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface NotificationsConfig {

    /**
     * The URL to send the requests to, instead of the one of the region.
     */
    Optional<URI> endpointOverride();
}
