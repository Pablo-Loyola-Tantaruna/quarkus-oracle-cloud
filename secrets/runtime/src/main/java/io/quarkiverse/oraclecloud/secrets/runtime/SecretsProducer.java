package io.quarkiverse.oraclecloud.secrets.runtime;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.secrets.SecretsClient;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientFactory;
import io.quarkus.arc.DefaultBean;

@Singleton
public class SecretsProducer {

    private final OracleCloudClientFactory factory;
    private final SecretsConfig config;

    public SecretsProducer(OracleCloudClientFactory factory, SecretsConfig config) {
        this.factory = factory;
        this.config = config;
    }

    @Produces
    @Singleton
    @DefaultBean
    public SecretsClient client() {
        return factory.create(SecretsClient.builder(), "Vault secrets", config.endpointOverride(),
                "quarkus.oracle-cloud.secrets.endpoint-override", SecretsClient::setRegion);
    }

    void close(@Disposes SecretsClient client) {
        client.close();
    }
}
