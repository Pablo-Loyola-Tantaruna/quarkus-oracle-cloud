package io.quarkiverse.oraclecloud.secrets.runtime;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkus.oracle-cloud.secrets")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface SecretsBuildTimeConfig {

    /**
     * Whether the application gets a client and a credentials provider for Vault secrets.
     */
    @WithDefault("true")
    boolean enabled();
}
