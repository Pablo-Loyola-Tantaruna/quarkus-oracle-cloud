package io.quarkiverse.oraclecloud.common.runtime;

import java.nio.file.Path;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * What every OCI client of the application has in common.
 */
@ConfigMapping(prefix = "quarkus.oracle-cloud")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface OracleCloudConfig {

    /**
     * The identifier of the region, for example `us-ashburn-1`. It takes precedence over the region of the config file.
     */
    Optional<String> region();

    /**
     * The name of the TLS configuration that the clients use, for example to trust a private certificate authority. By
     * default they trust the certificate authorities of the JVM.
     */
    Optional<String> tlsConfigurationName();

    /**
     * The name of the proxy configuration that the clients use. By default they use the one without a name, if there is one.
     * `none` turns the proxy off.
     */
    Optional<String> proxyConfigurationName();

    /**
     * How requests are authenticated.
     */
    Auth auth();

    interface Auth {

        /**
         * Where the credentials come from. There is no default, so that an application never uses the credentials of the
         * machine without being told to. An application that has its own bean of the type
         * `com.oracle.bmc.auth.BasicAuthenticationDetailsProvider` uses that one instead.
         */
        Optional<Type> type();

        /**
         * The config file of the OCI command line.
         */
        ConfigFile configFile();

        /**
         * An API key.
         */
        ApiKey apiKey();
    }

    enum Type {
        /**
         * A profile of the config file that the OCI command line and the SDKs share.
         */
        CONFIG_FILE,
        /**
         * An API key given with the `quarkus.oracle-cloud.auth.api-key` properties.
         */
        API_KEY,
        /**
         * The compute instance that the application runs on. Not tested yet.
         */
        INSTANCE_PRINCIPAL,
        /**
         * The resource that the application runs in, for example a function. Not tested yet.
         */
        RESOURCE_PRINCIPAL
    }

    interface ConfigFile {

        /**
         * The path of the file. By default the SDK looks for `~/.oci/config`.
         */
        Optional<Path> path();

        /**
         * The profile to use.
         */
        @WithDefault("DEFAULT")
        String profile();
    }

    interface ApiKey {

        /**
         * The OCID of the tenancy.
         */
        Optional<String> tenantId();

        /**
         * The OCID of the user that owns the API key.
         */
        Optional<String> userId();

        /**
         * The fingerprint of the API key.
         */
        Optional<String> fingerprint();

        /**
         * The private key, in the PEM format. It must not be encrypted. Either this or `private-key-file` is required.
         */
        Optional<String> privateKey();

        /**
         * The PEM file with the private key. It must not be encrypted.
         */
        Optional<Path> privateKeyFile();
    }
}
