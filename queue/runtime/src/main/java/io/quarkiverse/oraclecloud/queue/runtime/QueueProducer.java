package io.quarkiverse.oraclecloud.queue.runtime;

import java.net.URI;
import java.util.Set;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.queue.QueueAdminClient;
import com.oracle.bmc.queue.QueueClient;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientFactory;
import io.quarkus.arc.DefaultBean;
import io.quarkus.runtime.configuration.ConfigurationException;

@Singleton
public class QueueProducer {

    private static final String MESSAGES_ENDPOINT = "quarkus.oracle-cloud.queue.messages-endpoint";

    private final OracleCloudClientFactory factory;
    private final QueueConfig config;

    public QueueProducer(OracleCloudClientFactory factory, QueueConfig config) {
        this.factory = factory;
        this.config = config;
    }

    @Produces
    @Singleton
    @DefaultBean
    public QueueAdminClient adminClient() {
        return factory.create(QueueAdminClient.builder(), "Queue", config.endpointOverride(),
                "quarkus.oracle-cloud.queue.endpoint-override", QueueAdminClient::setRegion);
    }

    /**
     * The SDK would use the URL of the region, which does not accept the messages of a queue.
     */
    @Produces
    @Singleton
    @DefaultBean
    public QueueClient client() {
        URI endpoint = config.messagesEndpoint().orElseThrow(() -> new ConfigurationException(
                "The messages endpoint of the queue is not known. Set " + MESSAGES_ENDPOINT, Set.of(MESSAGES_ENDPOINT)));
        return factory.create(QueueClient.builder(), endpoint);
    }

    void close(@Disposes QueueAdminClient client) {
        client.close();
    }

    void close(@Disposes QueueClient client) {
        client.close();
    }
}
