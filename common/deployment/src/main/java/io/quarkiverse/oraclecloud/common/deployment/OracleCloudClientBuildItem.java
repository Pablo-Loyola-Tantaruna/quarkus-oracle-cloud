package io.quarkiverse.oraclecloud.common.deployment;

import org.jboss.jandex.DotName;

import io.quarkus.builder.item.MultiBuildItem;

/**
 * The client of one service, produced by the extension of that service. It gets the emulator in dev mode and in tests, and
 * it is created when the application starts if a bean injects it.
 */
public final class OracleCloudClientBuildItem extends MultiBuildItem {

    private final DotName producer;
    private final String endpointProperty;

    /**
     * @param producer the class with the producer methods of the client
     * @param endpointProperty the property with the URL that the client sends its requests to
     */
    public OracleCloudClientBuildItem(Class<?> producer, String endpointProperty) {
        this.producer = DotName.createSimple(producer);
        this.endpointProperty = endpointProperty;
    }

    public DotName getProducer() {
        return producer;
    }

    public String getEndpointProperty() {
        return endpointProperty;
    }
}
