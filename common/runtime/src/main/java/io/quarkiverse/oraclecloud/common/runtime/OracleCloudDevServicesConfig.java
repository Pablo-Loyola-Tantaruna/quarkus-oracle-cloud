package io.quarkiverse.oraclecloud.common.runtime;

import java.util.Map;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigDocMapKey;
import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.quarkus.runtime.configuration.MemorySize;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * The emulator that runs in dev mode and in tests.
 */
@ConfigMapping(prefix = "quarkus.oracle-cloud.devservices")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface OracleCloudDevServicesConfig {

    /**
     * Whether the emulator is started when neither an endpoint nor credentials are configured.
     */
    @WithDefault("true")
    boolean enabled();

    /**
     * The image of the emulator.
     */
    @WithDefault("floci/floci-oci:0.9.1")
    String imageName();

    /**
     * Environment variables of the container.
     */
    @ConfigDocMapKey("environment-variable-name")
    Map<String, String> containerEnv();

    /**
     * The most memory that the container may use. There is no limit by default.
     */
    Optional<MemorySize> memoryLimit();
}
