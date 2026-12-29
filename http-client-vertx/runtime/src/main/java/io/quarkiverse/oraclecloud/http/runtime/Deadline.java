package io.quarkiverse.oraclecloud.http.runtime;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.function.Consumer;

import io.vertx.core.internal.ContextInternal;

/**
 * Reports a timeout when the server makes no progress. It is armed only while the server is the one to wait for, so a slow
 * reader of the response or a slow source of the request body never causes a timeout. The timer runs on the event loop of the
 * request, because the thread of the caller may be blocked until the response arrives.
 */
final class Deadline {

    private static final long NO_TIMER = -1;

    private final ContextInternal context;
    private final Duration timeout;
    private final Consumer<Throwable> onTimeout;
    private long timer = NO_TIMER;

    Deadline(ContextInternal context, Duration timeout, Consumer<Throwable> onTimeout) {
        this.context = context;
        this.timeout = timeout;
        this.onTimeout = onTimeout;
    }

    synchronized void arm() {
        disarm();
        if (timeout.toMillis() > 0) {
            timer = context.setTimer(timeout.toMillis(), this::expire);
        }
    }

    synchronized void disarm() {
        if (timer != NO_TIMER) {
            context.owner().cancelTimer(timer);
            timer = NO_TIMER;
        }
    }

    private void expire(long expired) {
        synchronized (this) {
            if (timer != expired) {
                return;
            }
            timer = NO_TIMER;
        }
        onTimeout.accept(exception());
    }

    SocketTimeoutException exception() {
        return new SocketTimeoutException("The server did not respond within " + timeout.toMillis() + " ms");
    }
}
