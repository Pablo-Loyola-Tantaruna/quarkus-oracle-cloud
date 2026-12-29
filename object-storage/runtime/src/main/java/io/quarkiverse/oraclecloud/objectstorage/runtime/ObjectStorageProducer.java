package io.quarkiverse.oraclecloud.objectstorage.runtime;

import java.net.URI;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.auth.BasicAuthenticationDetailsProvider;
import com.oracle.bmc.http.client.HttpProvider;
import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudConfig;
import io.quarkus.arc.DefaultBean;
import io.quarkus.runtime.configuration.ConfigurationException;

@Singleton
public class ObjectStorageProducer {

    private static final String REGION = "quarkus.oracle-cloud.region";
    private static final String ENDPOINT = "quarkus.oracle-cloud.object-storage.endpoint-override";

    private final OracleCloudConfig cloud;
    private final ObjectStorageConfig config;

    public ObjectStorageProducer(OracleCloudConfig cloud, ObjectStorageConfig config) {
        this.cloud = cloud;
        this.config = config;
    }

    /**
     * The warning of the SDK about streams is about Apache HttpClient, which is not used here.
     */
    @Produces
    @Singleton
    @DefaultBean
    public ObjectStorageClient client(BasicAuthenticationDetailsProvider authentication, HttpProvider httpProvider) {
        ObjectStorageClient client = ObjectStorageClient.builder()
                .httpProvider(httpProvider)
                .isStreamWarningEnabled(false)
                .build(authentication);
        Optional<URI> endpoint = config.endpointOverride();
        if (endpoint.isPresent()) {
            client.setEndpoint(endpoint.get().toString());
        } else {
            cloud.region().ifPresent(client::setRegion);
        }
        if (client.getEndpoint() == null) {
            client.close();
            throw new ConfigurationException(
                    "The region of Object Storage is not known. Set " + REGION + " or " + ENDPOINT, Set.of(REGION, ENDPOINT));
        }
        return client;
    }

    void close(@Disposes ObjectStorageClient client) {
        client.close();
    }
}
