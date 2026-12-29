package io.quarkiverse.oraclecloud.http.runtime;

import java.util.Objects;
import java.util.ServiceLoader;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.oracle.bmc.http.client.HttpClientBuilder;
import com.oracle.bmc.http.client.HttpProvider;
import com.oracle.bmc.http.client.HttpProviderCapability;
import com.oracle.bmc.http.client.Serializer;
import com.oracle.bmc.http.client.StandardHttpProviderCapability;

import io.quarkus.arc.Arc;
import io.quarkus.arc.ArcContainer;
import io.quarkus.arc.InstanceHandle;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientOptions;

/**
 * Sends the requests of the OCI Java SDK with the HTTP client of Vert.x.
 */
public class VertxHttpProvider implements HttpProvider {

    private final Supplier<Vertx> vertx;
    private final Consumer<HttpClientOptions> customizer;

    /**
     * Used by the SDK, which looks a provider up with the {@link ServiceLoader} when a client is built without
     * one. The SDK keeps this instance for the life of the JVM, so Vert.x is looked up again for every client.
     */
    public VertxHttpProvider() {
        this(VertxHttpProvider::vertxOfTheApplication, options -> {
        });
    }

    public VertxHttpProvider(Vertx vertx) {
        this(vertx, options -> {
        });
    }

    /**
     * @param customizer changes the options of every client, for example to apply a TLS configuration of Quarkus. The
     *        properties set on the builder of a client take precedence
     */
    public VertxHttpProvider(Vertx vertx, Consumer<HttpClientOptions> customizer) {
        this(() -> vertx, Objects.requireNonNull(customizer, "customizer"));
        Objects.requireNonNull(vertx, "vertx");
    }

    private VertxHttpProvider(Supplier<Vertx> vertx, Consumer<HttpClientOptions> customizer) {
        this.vertx = vertx;
        this.customizer = customizer;
    }

    @Override
    public HttpClientBuilder newBuilder() {
        HttpClientOptions options = VertxHttpClientBuilder.defaultOptions();
        customizer.accept(options);
        return new VertxHttpClientBuilder(vertx.get(), options);
    }

    @Override
    public Serializer getSerializer() {
        return Jackson3Serializer.INSTANCE;
    }

    @Override
    public boolean hasCapability(HttpProviderCapability capability) {
        return capability == StandardHttpProviderCapability.PARAMETERIZED_ENDPOINTS;
    }

    private static Vertx vertxOfTheApplication() {
        ArcContainer container = Arc.container();
        InstanceHandle<Vertx> vertx = container == null ? null : container.instance(Vertx.class);
        if (vertx == null || !vertx.isAvailable()) {
            throw new IllegalStateException(
                    "No Vert.x instance found. Outside of a Quarkus application, pass new VertxHttpProvider(vertx) to the client builder");
        }
        return vertx.get();
    }
}
