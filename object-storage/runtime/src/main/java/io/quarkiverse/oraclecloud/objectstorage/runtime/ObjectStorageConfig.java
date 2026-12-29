package io.quarkiverse.oraclecloud.objectstorage.runtime;

import java.net.URI;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "quarkus.oracle-cloud.object-storage")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface ObjectStorageConfig {

    /**
     * The URL to send the requests to, instead of the one of the region.
     */
    Optional<URI> endpointOverride();
}
