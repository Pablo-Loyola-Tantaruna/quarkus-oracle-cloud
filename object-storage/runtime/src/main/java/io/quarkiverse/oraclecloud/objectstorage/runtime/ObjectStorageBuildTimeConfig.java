package io.quarkiverse.oraclecloud.objectstorage.runtime;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.oracle-cloud.object-storage")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface ObjectStorageBuildTimeConfig {

    /**
     * Whether the application gets an Object Storage client.
     */
    @WithDefault("true")
    boolean enabled();
}
