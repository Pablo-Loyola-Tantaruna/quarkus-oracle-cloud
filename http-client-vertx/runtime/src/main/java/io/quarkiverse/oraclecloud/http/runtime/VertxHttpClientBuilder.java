package io.quarkiverse.oraclecloud.http.runtime;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import javax.net.ssl.TrustManagerFactory;

import com.oracle.bmc.http.client.ClientProperty;
import com.oracle.bmc.http.client.HttpClient;
import com.oracle.bmc.http.client.HttpClientBuilder;
import com.oracle.bmc.http.client.ProxyConfiguration;
import com.oracle.bmc.http.client.RequestInterceptor;
import com.oracle.bmc.http.client.StandardClientProperties;

import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.http.PoolOptions;
import io.vertx.core.net.ProxyOptions;
import io.vertx.core.net.ProxyType;
import io.vertx.core.net.TrustOptions;

class VertxHttpClientBuilder implements HttpClientBuilder {

    private static final int DEFAULT_POOL_SIZE = 50;
    private static final int KEEP_ALIVE_SECONDS = 20;

    private final Vertx vertx;
    private final List<PrioritizedInterceptor> interceptors = new ArrayList<>();
    private final HttpClientOptions options;
    private String baseUri;
    private int poolSize = DEFAULT_POOL_SIZE;
    private Duration connectTimeout = Duration.ofSeconds(10);
    private Duration readTimeout = Duration.ofSeconds(60);

    VertxHttpClientBuilder(Vertx vertx, HttpClientOptions options) {
        this.vertx = vertx;
        this.options = options;
    }

    static HttpClientOptions defaultOptions() {
        return new HttpClientOptions().setKeepAliveTimeout(KEEP_ALIVE_SECONDS);
    }

    @Override
    public HttpClientBuilder baseUri(URI uri) {
        return baseUri(uri.toString());
    }

    @Override
    public HttpClientBuilder baseUri(String uri) {
        this.baseUri = uri;
        return this;
    }

    /**
     * Request bodies are always streamed, so {@link StandardClientProperties#BUFFER_REQUEST} changes nothing, and there is
     * no thread pool whose core threads could time out. A property that would change what is sent or who is trusted is
     * rejected instead of ignored.
     */
    @Override
    public <T> HttpClientBuilder property(ClientProperty<T> key, T value) {
        if (key == StandardClientProperties.CONNECT_TIMEOUT) {
            connectTimeout = (Duration) value;
        } else if (key == StandardClientProperties.READ_TIMEOUT) {
            readTimeout = (Duration) value;
        } else if (key == StandardClientProperties.ASYNC_POOL_SIZE) {
            poolSize = (Integer) value;
        } else if (key == StandardClientProperties.TRUST_STORE) {
            options.setTrustOptions(trust((KeyStore) value));
        } else if (key == StandardClientProperties.PROXY) {
            options.setProxyOptions(proxy((ProxyConfiguration) value));
        } else if (key != StandardClientProperties.BUFFER_REQUEST
                && key != StandardClientProperties.ASYNC_POOL_CORE_THREAD_TIMEOUT_ENABLED) {
            throw new IllegalArgumentException("The Vert.x HTTP client does not support the property " + key);
        }
        return this;
    }

    @Override
    public HttpClientBuilder registerRequestInterceptor(int priority, RequestInterceptor interceptor) {
        interceptors.add(new PrioritizedInterceptor(priority, interceptor));
        return this;
    }

    @Override
    public HttpClient build() {
        Objects.requireNonNull(baseUri, "baseUri");
        List<RequestInterceptor> sorted = interceptors.stream()
                .sorted(Comparator.comparingInt(PrioritizedInterceptor::priority))
                .map(PrioritizedInterceptor::interceptor)
                .toList();
        return new VertxHttpClient(vertx, vertx.createHttpClient(options, new PoolOptions().setHttp1MaxSize(poolSize)),
                baseUri, sorted, connectTimeout, readTimeout);
    }

    /**
     * @return null for a direct connection
     */
    private static ProxyOptions proxy(ProxyConfiguration configuration) {
        Proxy proxy = configuration.getProxy();
        if (proxy.type() == Proxy.Type.DIRECT) {
            return null;
        }
        InetSocketAddress address = (InetSocketAddress) proxy.address();
        ProxyOptions options = new ProxyOptions()
                .setType(proxy.type() == Proxy.Type.SOCKS ? ProxyType.SOCKS5 : ProxyType.HTTP)
                .setHost(address.getHostString())
                .setPort(address.getPort())
                .setUsername(configuration.getUsername());
        return configuration.getPassword() == null ? options
                : options.setPassword(new String(configuration.getPassword()));
    }

    private static TrustOptions trust(KeyStore trustStore) {
        try {
            TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trustStore);
            return TrustOptions.wrap(factory);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("The trust store cannot be used", e);
        }
    }

    private record PrioritizedInterceptor(int priority, RequestInterceptor interceptor) {
    }
}
