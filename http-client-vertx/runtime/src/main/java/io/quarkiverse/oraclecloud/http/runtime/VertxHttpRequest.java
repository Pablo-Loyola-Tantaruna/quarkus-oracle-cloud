package io.quarkiverse.oraclecloud.http.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;

import com.oracle.bmc.http.client.HttpRequest;
import com.oracle.bmc.http.client.HttpResponse;
import com.oracle.bmc.http.client.Method;
import com.oracle.bmc.http.client.RequestInterceptor;

import io.quarkus.runtime.BlockingOperationNotAllowedException;
import io.vertx.core.Context;

class VertxHttpRequest implements HttpRequest {

    static final long UNKNOWN_LENGTH = -1;

    private final VertxHttpClient client;
    private final Method method;
    private final Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, Object> attributes = new HashMap<>();
    private RequestTarget target;
    private Object body;
    private long bodyLength = UNKNOWN_LENGTH;
    private Executor offloadExecutor;

    VertxHttpRequest(VertxHttpClient client, Method method, RequestTarget target) {
        this.client = client;
        this.method = method;
        this.target = target;
    }

    @Override
    public Method method() {
        return method;
    }

    /**
     * Converts a model to JSON right away, because the text that is signed has to be the text that is sent.
     */
    @Override
    public HttpRequest body(Object body) {
        bodyLength = UNKNOWN_LENGTH;
        if (body == null) {
            this.body = "";
        } else if (body instanceof String || body instanceof InputStream) {
            this.body = body;
        } else {
            try {
                this.body = Jackson3Serializer.INSTANCE.writeValueAsString(body);
            } catch (IOException e) {
                throw new IllegalArgumentException("The request body cannot be written as JSON", e);
            }
        }
        return this;
    }

    @Override
    public HttpRequest body(InputStream body, long contentLength) {
        this.body = body;
        this.bodyLength = contentLength;
        return this;
    }

    @Override
    public Object body() {
        return body;
    }

    long bodyLength() {
        return bodyLength;
    }

    @Override
    public HttpRequest appendPathPart(String encodedPathPart) {
        target = target.appendPath(encodedPathPart);
        return this;
    }

    @Override
    public HttpRequest query(String name, String value) {
        target = target.addQuery(name, value);
        return this;
    }

    @Override
    public URI uri() {
        return target.uri();
    }

    @Override
    public HttpRequest header(String name, String value) {
        headers.computeIfAbsent(name, n -> new ArrayList<>()).add(value);
        return this;
    }

    @Override
    public Map<String, List<String>> headers() {
        return headers;
    }

    @Override
    public Object attribute(String name) {
        return attributes.get(name);
    }

    @Override
    public HttpRequest removeAttribute(String name) {
        attributes.remove(name);
        return this;
    }

    @Override
    public HttpRequest attribute(String name, Object value) {
        attributes.put(name, value);
        return this;
    }

    /**
     * Only the blocking clients of the SDK set an executor. It runs its tasks on the calling thread, which then waits for
     * the response, so on an event loop the request could never complete.
     */
    @Override
    public HttpRequest offloadExecutor(Executor executor) {
        if (Context.isOnEventLoopThread()) {
            throw new BlockingOperationNotAllowedException(
                    "A blocking OCI client was called on an event loop thread. Call it from a method annotated with @Blocking or use the asynchronous client");
        }
        this.offloadExecutor = executor;
        return this;
    }

    @Override
    public HttpRequest copy() {
        VertxHttpRequest copy = new VertxHttpRequest(client, method, target);
        headers.forEach((name, values) -> copy.headers.put(name, new ArrayList<>(values)));
        copy.attributes.putAll(attributes);
        copy.body = body;
        copy.bodyLength = bodyLength;
        copy.offloadExecutor = offloadExecutor;
        return copy;
    }

    @Override
    public void discard() {
    }

    @Override
    public CompletionStage<HttpResponse> execute() {
        CompletableFuture<HttpResponse> result = new CompletableFuture<>();
        if (offloadExecutor == null && Context.isOnEventLoopThread()) {
            client.workerExecutor().execute(() -> interceptAndSend(result));
        } else {
            interceptAndSend(result);
        }
        return result;
    }

    /**
     * The interceptors sign the request. They may read the private key and the whole body, so they never run on an event
     * loop.
     */
    private void interceptAndSend(CompletableFuture<HttpResponse> result) {
        try {
            for (RequestInterceptor interceptor : client.interceptors) {
                interceptor.intercept(this);
            }
            new HttpExchange(client, this, offloadExecutor == null ? client.workerExecutor() : offloadExecutor, result).start();
        } catch (Exception e) {
            result.completeExceptionally(e);
        } catch (Error e) {
            result.completeExceptionally(HttpProcessingException.of(e));
        }
    }
}
