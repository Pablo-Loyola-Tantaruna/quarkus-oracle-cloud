package io.quarkiverse.oraclecloud.http.runtime;

import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Builds the URI of a request. The SDK signs the path and the query of {@link #uri()}, so exactly the same text must be
 * sent. The parts are already percent-encoded, with a few exceptions in the SDK, so only the characters that are not
 * allowed in a URI are encoded here.
 */
final class RequestTarget {

    private static final String UNRESERVED = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-._~";
    private static final String ALLOWED_IN_PATH = UNRESERVED + "!$&'()*+,;=:@/";
    private static final String ALLOWED_IN_QUERY = UNRESERVED + "!$'()*,;:@/?";

    private final String endpoint;
    private final String path;
    private final String query;

    RequestTarget(String endpoint) {
        this(endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint, "", "");
    }

    private RequestTarget(String endpoint, String path, String query) {
        this.endpoint = endpoint;
        this.path = path;
        this.query = query;
    }

    RequestTarget appendPath(String part) {
        if (part.isEmpty()) {
            return this;
        }
        String encoded = encode(part, ALLOWED_IN_PATH);
        if (path.endsWith("/") && encoded.startsWith("/")) {
            return new RequestTarget(endpoint, path + encoded.substring(1), query);
        }
        String separator = path.endsWith("/") || encoded.startsWith("/") ? "" : "/";
        return new RequestTarget(endpoint, path + separator + encoded, query);
    }

    RequestTarget addQuery(String name, String value) {
        String parameter = encode(name, ALLOWED_IN_QUERY) + "=" + encode(value, ALLOWED_IN_QUERY);
        return new RequestTarget(endpoint, path, query.isEmpty() ? parameter : query + "&" + parameter);
    }

    URI uri() {
        return URI.create(endpoint + path + (query.isEmpty() ? "" : "?" + query));
    }

    private static String encode(String text, String allowed) {
        StringBuilder encoded = new StringBuilder(text.length());
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            if (allowed.indexOf(codePoint) >= 0 || (codePoint == '%' && isEscape(text, i))) {
                encoded.appendCodePoint(codePoint);
            } else {
                for (byte b : Character.toString(codePoint).getBytes(StandardCharsets.UTF_8)) {
                    encoded.append('%')
                            .append(Character.toUpperCase(Character.forDigit((b >> 4) & 0xF, 16)))
                            .append(Character.toUpperCase(Character.forDigit(b & 0xF, 16)));
                }
            }
            i += Character.charCount(codePoint);
        }
        return encoded.toString();
    }

    private static boolean isEscape(String text, int index) {
        return index + 2 < text.length() && Character.digit(text.charAt(index + 1), 16) >= 0
                && Character.digit(text.charAt(index + 2), 16) >= 0;
    }
}
