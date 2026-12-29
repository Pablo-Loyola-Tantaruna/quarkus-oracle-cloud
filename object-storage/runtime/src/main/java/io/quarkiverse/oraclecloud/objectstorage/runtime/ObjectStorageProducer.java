package io.quarkiverse.oraclecloud.objectstorage.runtime;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.objectstorage.ObjectStorageClient;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientFactory;
import io.quarkus.arc.DefaultBean;

@Singleton
public class ObjectStorageProducer {

    private final OracleCloudClientFactory factory;
    private final ObjectStorageConfig config;

    public ObjectStorageProducer(OracleCloudClientFactory factory, ObjectStorageConfig config) {
        this.factory = factory;
        this.config = config;
    }

    /**
     * The warning of the SDK about streams is about Apache HttpClient, which is not used here.
     */
    @Produces
    @Singleton
    @DefaultBean
    public ObjectStorageClient client() {
        return factory.create(ObjectStorageClient.builder().isStreamWarningEnabled(false), "Object Storage",
                config.endpointOverride(), "quarkus.oracle-cloud.object-storage.endpoint-override",
                ObjectStorageClient::setRegion);
    }

    void close(@Disposes ObjectStorageClient client) {
        client.close();
    }
}
