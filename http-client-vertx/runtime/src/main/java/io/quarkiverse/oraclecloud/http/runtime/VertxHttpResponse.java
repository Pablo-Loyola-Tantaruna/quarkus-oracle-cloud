package io.quarkiverse.oraclecloud.http.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.oracle.bmc.http.client.HttpResponse;

import io.vertx.core.http.HttpClientResponse;

class VertxHttpResponse implements HttpResponse {

    private final int status;
    private final Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final ResponseBody body;

    VertxHttpResponse(HttpClientResponse response, ResponseBody body) {
        this.status = response.statusCode();
        response.headers().forEach((name, value) -> headers.computeIfAbsent(name, n -> new ArrayList<>()).add(value));
        this.body = body;
    }

    @Override
    public int status() {
        return status;
    }

    @Override
    public Map<String, List<String>> headers() {
        return headers;
    }

    @Override
    public CompletionStage<InputStream> streamBody() {
        return CompletableFuture.completedFuture(body.stream());
    }

    @Override
    public <T> CompletionStage<T> body(Class<T> type) {
        return parse(json -> Jackson3Serializer.INSTANCE.readValue(json, type));
    }

    @Override
    public <T> CompletionStage<List<T>> listBody(Class<T> type) {
        return parse(json -> Jackson3Serializer.INSTANCE.readList(json, type));
    }

    @Override
    public CompletionStage<String> textBody() {
        return body.bytes().thenApply(text -> new String(text, StandardCharsets.UTF_8));
    }

    @Override
    public void close() {
        body.closeIfUnclaimed();
    }

    private <T> CompletionStage<T> parse(Parser<T> parser) {
        return body.bytes().thenApply(json -> {
            if (json.length == 0) {
                return null;
            }
            try {
                return parser.parse(json);
            } catch (IOException e) {
                throw HttpProcessingException.of(e);
            }
        });
    }

    private interface Parser<T> {
        T parse(byte[] json) throws IOException;
    }
}
