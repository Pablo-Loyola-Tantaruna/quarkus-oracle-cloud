package io.quarkiverse.oraclecloud.notifications.runtime;

import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.ons.NotificationControlPlaneClient;
import com.oracle.bmc.ons.NotificationDataPlaneClient;

import io.quarkiverse.oraclecloud.common.runtime.OracleCloudClientFactory;
import io.quarkus.arc.DefaultBean;

@Singleton
public class NotificationsProducer {

    private static final String SERVICE = "Notifications";
    private static final String ENDPOINT = "quarkus.oracle-cloud.notifications.endpoint-override";

    private final OracleCloudClientFactory factory;
    private final NotificationsConfig config;

    public NotificationsProducer(OracleCloudClientFactory factory, NotificationsConfig config) {
        this.factory = factory;
        this.config = config;
    }

    /**
     * Publishes messages and manages subscriptions.
     */
    @Produces
    @Singleton
    @DefaultBean
    public NotificationDataPlaneClient dataPlaneClient() {
        return factory.create(NotificationDataPlaneClient.builder(), SERVICE, config.endpointOverride(), ENDPOINT,
                NotificationDataPlaneClient::setRegion);
    }

    /**
     * Manages topics.
     */
    @Produces
    @Singleton
    @DefaultBean
    public NotificationControlPlaneClient controlPlaneClient() {
        return factory.create(NotificationControlPlaneClient.builder(), SERVICE, config.endpointOverride(), ENDPOINT,
                NotificationControlPlaneClient::setRegion);
    }

    void close(@Disposes NotificationDataPlaneClient client) {
        client.close();
    }

    void close(@Disposes NotificationControlPlaneClient client) {
        client.close();
    }
}
