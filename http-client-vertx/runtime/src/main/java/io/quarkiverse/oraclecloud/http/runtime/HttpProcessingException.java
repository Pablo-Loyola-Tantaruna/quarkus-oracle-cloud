package io.quarkiverse.oraclecloud.http.runtime;

/**
 * A request that got no usable response, for example because the connection failed or the body could not be parsed. The
 * SDK counts these failures in its circuit breaker and may retry them.
 */
public class HttpProcessingException extends RuntimeException {

    public HttpProcessingException(String message, Throwable cause) {
        super(message, cause);
    }

    static HttpProcessingException of(Throwable cause) {
        return cause instanceof HttpProcessingException processing ? processing
                : new HttpProcessingException(cause.toString(), cause);
    }
}
