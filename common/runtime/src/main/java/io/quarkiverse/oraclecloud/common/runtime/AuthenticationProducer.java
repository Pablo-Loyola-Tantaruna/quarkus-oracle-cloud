package io.quarkiverse.oraclecloud.common.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.Region;
import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.auth.ConfigFileAuthenticationDetailsProvider;
import com.oracle.bmc.auth.InstancePrincipalsAuthenticationDetailsProvider;
import com.oracle.bmc.auth.ResourcePrincipalAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimpleAuthenticationDetailsProvider;
import com.oracle.bmc.auth.SimplePrivateKeySupplier;
import com.oracle.bmc.auth.StringPrivateKeySupplier;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudConfig.ApiKey;
import io.quarkiverse.oraclecloud.common.runtime.OracleCloudConfig.ConfigFile;
import io.quarkiverse.oraclecloud.common.runtime.OracleCloudConfig.Type;
import io.quarkus.arc.DefaultBean;
import io.quarkus.runtime.configuration.ConfigurationException;

@Singleton
public class AuthenticationProducer {

    private static final String AUTH = "quarkus.oracle-cloud.auth.";
    private static final String TYPE = AUTH + "type";
    private static final String CONFIG_FILE_PATH = AUTH + "config-file.path";
    private static final String CONFIG_FILE_PROFILE = AUTH + "config-file.profile";
    private static final String API_KEY = AUTH + "api-key.";
    private static final String PRIVATE_KEY = API_KEY + "private-key";
    private static final String PRIVATE_KEY_FILE = API_KEY + "private-key-file";

    private final OracleCloudConfig config;

    public AuthenticationProducer(OracleCloudConfig config) {
        this.config = config;
    }

    @Produces
    @Singleton
    @DefaultBean
    public BasicAuthenticationDetailsProvider authentication() {
        Type type = config.auth().type().orElseThrow(() -> new ConfigurationException(
                TYPE + " is required. Set it to config-file, api-key, instance-principal or resource-principal", Set.of(TYPE)));
        return switch (type) {
            case CONFIG_FILE -> configFile(config.auth().configFile());
            case API_KEY -> apiKey(config.auth().apiKey());
            case INSTANCE_PRINCIPAL -> InstancePrincipalsAuthenticationDetailsProvider.builder().build();
            case RESOURCE_PRINCIPAL -> ResourcePrincipalAuthenticationDetailsProvider.builder().build();
        };
    }

    private static BasicAuthenticationDetailsProvider configFile(ConfigFile file) {
        String profile = file.profile();
        try {
            return file.path().isPresent()
                    ? new ConfigFileAuthenticationDetailsProvider(file.path().get().toString(), profile)
                    : new ConfigFileAuthenticationDetailsProvider(profile);
        } catch (IOException | RuntimeException e) {
            throw new ConfigurationException("The profile " + profile + " of the OCI config file "
                    + file.path().map(Path::toString).orElse("~/.oci/config") + " cannot be used: " + e.getMessage()
                    + ". Check " + CONFIG_FILE_PATH + " and " + CONFIG_FILE_PROFILE + ", or set " + TYPE
                    + " to authenticate in another way", e, Set.of(CONFIG_FILE_PATH, CONFIG_FILE_PROFILE, TYPE));
        }
    }

    private BasicAuthenticationDetailsProvider apiKey(ApiKey key) {
        return SimpleAuthenticationDetailsProvider.builder()
                .tenantId(required(key.tenantId(), "tenant-id"))
                .userId(required(key.userId(), "user-id"))
                .fingerprint(required(key.fingerprint(), "fingerprint"))
                .privateKeySupplier(privateKey(key))
                .region(config.region().flatMap(AuthenticationProducer::knownRegion).orElse(null))
                .build();
    }

    private static Supplier<InputStream> privateKey(ApiKey key) {
        if (key.privateKey().isPresent() == key.privateKeyFile().isPresent()) {
            throw new ConfigurationException("Set either " + PRIVATE_KEY + " or " + PRIVATE_KEY_FILE + " when " + TYPE
                    + " is api-key, and not both", Set.of(PRIVATE_KEY, PRIVATE_KEY_FILE));
        }
        if (key.privateKey().isPresent()) {
            return new StringPrivateKeySupplier(key.privateKey().get());
        }
        Path file = key.privateKeyFile().get();
        if (!Files.isReadable(file)) {
            throw new ConfigurationException(
                    "The file " + file + " in " + PRIVATE_KEY_FILE + " does not exist or cannot be read",
                    Set.of(PRIVATE_KEY_FILE));
        }
        return new SimplePrivateKeySupplier(file.toString());
    }

    private static String required(Optional<String> value, String name) {
        String property = API_KEY + name;
        return value.orElseThrow(() -> new ConfigurationException(
                property + " is required when " + TYPE + " is api-key", Set.of(property)));
    }

    private static Optional<Region> knownRegion(String id) {
        try {
            return Optional.of(Region.fromRegionId(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
