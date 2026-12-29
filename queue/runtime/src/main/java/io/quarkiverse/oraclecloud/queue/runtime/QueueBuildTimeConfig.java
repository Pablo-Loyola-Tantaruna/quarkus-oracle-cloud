package io.quarkiverse.oraclecloud.queue.runtime;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.oracle-cloud.queue")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface QueueBuildTimeConfig {

    /**
     * Whether the application gets the clients for Queue.
     */
    @WithDefault("true")
    boolean enabled();
}
