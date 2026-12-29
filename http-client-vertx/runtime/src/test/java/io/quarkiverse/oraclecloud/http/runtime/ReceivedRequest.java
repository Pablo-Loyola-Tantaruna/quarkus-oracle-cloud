package io.quarkiverse.oraclecloud.http.runtime;

import io.vertx.core.MultiMap;
import io.vertx.core.http.HttpServerRequest;

record ReceivedRequest(String method, String uri, MultiMap headers, byte[] body) {

    static ReceivedRequest of(HttpServerRequest request, byte[] body) {
        return new ReceivedRequest(request.method().name(), request.uri(),
                MultiMap.caseInsensitiveMultiMap().addAll(request.headers()), body);
    }
}
