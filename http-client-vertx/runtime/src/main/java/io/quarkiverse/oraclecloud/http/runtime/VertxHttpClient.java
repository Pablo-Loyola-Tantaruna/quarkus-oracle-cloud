package io.quarkiverse.oraclecloud.http.runtime;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;

import com.oracle.bmc.http.client.HttpClient;
import com.oracle.bmc.http.client.HttpProviderCapability;
import com.oracle.bmc.http.client.HttpRequest;
import com.oracle.bmc.http.client.Method;
import com.oracle.bmc.http.client.RequestInterceptor;
import com.oracle.bmc.http.client.StandardHttpProviderCapability;
import com.oracle.bmc.http.client.internal.parameterizedendpoints.ParameterizedEndpointUtil;

import io.vertx.core.Vertx;
import io.vertx.core.http.HttpClientAgent;
import io.vertx.core.internal.ContextInternal;
import io.vertx.core.internal.VertxInternal;

class VertxHttpClient implements HttpClient {

    final Vertx vertx;
    final HttpClientAgent client;
    final List<RequestInterceptor> interceptors;
    final Duration connectTimeout;
    final Duration readTimeout;
    private final String baseUri;

    VertxHttpClient(Vertx vertx, HttpClientAgent client, String baseUri, List<RequestInterceptor> interceptors,
            Duration connectTimeout, Duration readTimeout) {
        this.vertx = vertx;
        this.client = client;
        this.baseUri = baseUri;
        this.interceptors = interceptors;
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }

    @Override
    public HttpRequest createRequest(Method method) {
        return createRequest(method, Map.of(), Map.of());
    }

    @Override
    public HttpRequest createRequest(Method method, Map<String, Object> requiredParameters, Map<String, Boolean> options) {
        String endpoint = ParameterizedEndpointUtil.INSTANCE.getEndpointWithPopulatedServiceParameters(baseUri,
                requiredParameters, options);
        return new VertxHttpRequest(this, method, new RequestTarget(endpoint));
    }

    @Override
    public boolean hasCapability(HttpProviderCapability capability) {
        return capability == StandardHttpProviderCapability.PARAMETERIZED_ENDPOINTS;
    }

    @Override
    public boolean isProcessingException(Exception e) {
        return e instanceof HttpProcessingException;
    }

    @Override
    public void close() {
        client.close();
    }

    /**
     * Runs work that may block, such as reading the request body, for a caller that does not wait for the response.
     */
    Executor workerExecutor() {
        return command -> {
            Callable<Void> task = () -> {
                command.run();
                return null;
            };
            vertx.executeBlocking(task, false);
        };
    }

    /**
     * The event loop that a request runs on. A worker context cannot be used, because its thread may be the one that waits
     * for the response.
     */
    ContextInternal eventLoopContext() {
        ContextInternal current = ContextInternal.current();
        return current != null && current.isEventLoopContext() && current.owner() == vertx ? current
                : ((VertxInternal) vertx).createEventLoopContext();
    }
}
