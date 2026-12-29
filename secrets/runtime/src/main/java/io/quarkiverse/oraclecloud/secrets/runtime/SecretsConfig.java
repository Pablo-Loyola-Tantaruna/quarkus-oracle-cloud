package io.quarkiverse.oraclecloud.secrets.runtime;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigDocMapKey;
import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "quarkus.oracle-cloud.secrets")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface SecretsConfig {

    /**
     * The URL to send the requests to, instead of the one of the region.
     */
    Optional<URI> endpointOverride();

    /**
     * Secrets with a password, for example for `quarkus.datasource.credentials-provider`.
     */
    @ConfigDocMapKey("credentials-provider-name")
    Map<String, PasswordSecret> credentialsProvider();

    interface PasswordSecret {

        /**
         * The OCID of the secret. Either this, or `vault-id` and `secret-name`, is required.
         */
        Optional<String> secretId();

        /**
         * The OCID of the vault that has the secret.
         */
        Optional<String> vaultId();

        /**
         * The name of the secret in the vault.
         */
        Optional<String> secretName();
    }
}
