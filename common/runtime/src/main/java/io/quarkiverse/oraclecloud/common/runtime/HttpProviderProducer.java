package io.quarkiverse.oraclecloud.common.runtime;

import java.util.Optional;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.oracle.bmc.http.client.HttpProvider;

import io.quarkiverse.oraclecloud.http.runtime.VertxHttpProvider;
import io.quarkus.arc.DefaultBean;
import io.quarkus.proxy.ProxyConfiguration;
import io.quarkus.proxy.ProxyConfigurationRegistry;
import io.quarkus.tls.TlsConfiguration;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.quarkus.tls.runtime.config.TlsConfigUtils;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.net.ProxyOptions;
import io.vertx.core.net.ProxyType;

@Singleton
public class HttpProviderProducer {

    private final OracleCloudConfig config;
    private final TlsConfigurationRegistry tlsRegistry;
    private final ProxyConfigurationRegistry proxyRegistry;

    public HttpProviderProducer(OracleCloudConfig config, TlsConfigurationRegistry tlsRegistry,
            ProxyConfigurationRegistry proxyRegistry) {
        this.config = config;
        this.tlsRegistry = tlsRegistry;
        this.proxyRegistry = proxyRegistry;
    }

    @Produces
    @Singleton
    @DefaultBean
    public HttpProvider httpProvider(Vertx vertx) {
        Optional<TlsConfiguration> tls = TlsConfiguration.from(tlsRegistry, config.tlsConfigurationName());
        Optional<ProxyConfiguration> proxy = proxyRegistry.get(config.proxyConfigurationName())
                .filter(configuration -> !ProxyConfigurationRegistry.NONE.equals(configuration.host()));
        return new VertxHttpProvider(vertx, options -> {
            tls.ifPresent(configuration -> TlsConfigUtils.configure(options, configuration));
            proxy.ifPresent(configuration -> configure(options, configuration));
        });
    }

    private static void configure(HttpClientOptions options, ProxyConfiguration configuration) {
        ProxyOptions proxy = new ProxyOptions()
                .setType(ProxyType.valueOf(configuration.type().name()))
                .setHost(configuration.host())
                .setPort(configuration.port());
        configuration.username().ifPresent(proxy::setUsername);
        configuration.password().ifPresent(proxy::setPassword);
        configuration.proxyConnectTimeout().ifPresent(proxy::setConnectTimeout);
        options.setProxyOptions(proxy);
        configuration.nonProxyHosts().ifPresent(options::setNonProxyHosts);
    }
}
