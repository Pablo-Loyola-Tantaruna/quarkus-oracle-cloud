package io.quarkiverse.oraclecloud.http.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import io.vertx.core.Context;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpClientResponse;
import io.vertx.core.internal.ContextInternal;

/**
 * Receives the body of a response. A few chunks are accepted before anyone asks for the body, so a connection returns to
 * the pool even when the caller ignores a small one. After that the server is slowed down to the speed of the reader.
 */
class ResponseBody {

    private static final int WINDOW = 32;

    private final ContextInternal context;
    private final HttpClientResponse response;
    private final Duration readTimeout;
    private final Executor executor;
    private final Deadline deadline;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final Deque<Buffer> chunks = new ArrayDeque<>();
    private int taken;
    private volatile boolean claimed;
    private boolean ended;
    private Throwable failure;
    private Runnable onEnd = () -> {
    };
    private CompletableFuture<byte[]> bytes;

    /**
     * Must be created on the event loop that delivers the response, before it delivers the first chunk.
     */
    ResponseBody(ContextInternal context, HttpClientResponse response, Duration readTimeout, Executor executor) {
        this.context = context;
        this.response = response;
        this.readTimeout = readTimeout;
        this.executor = executor;
        this.deadline = new Deadline(context, readTimeout, this::abort);
        response.pause();
        response.handler(this::receive).endHandler(ignored -> end(null)).exceptionHandler(this::end);
        response.fetch(WINDOW);
    }

    void onEnd(Runnable action) {
        onEnd = action;
    }

    /**
     * Gives the connection back when nobody asks for the body in time. A caller that was interrupted never does, because the
     * executor of a blocking client no longer runs its tasks.
     */
    void awaitClaim() {
        lock.lock();
        try {
            if (!claimed && !ended && failure == null) {
                deadline.arm();
            }
        } finally {
            lock.unlock();
        }
    }

    private void receive(Buffer chunk) {
        lock.lock();
        try {
            if (failure != null) {
                return;
            }
            chunks.add(chunk);
            changed.signalAll();
            if (bytes != null) {
                deadline.arm();
            }
        } finally {
            lock.unlock();
        }
    }

    private void end(Throwable cause) {
        Runnable completion = () -> {
        };
        lock.lock();
        try {
            if (ended || failure != null) {
                return;
            }
            ended = cause == null;
            failure = cause;
            changed.signalAll();
            deadline.disarm();
            if (bytes != null) {
                completion = bytesCompletion();
            }
        } finally {
            lock.unlock();
        }
        completion.run();
        onEnd.run();
    }

    /**
     * @return the whole body, which is kept because the SDK reads an error response again as text when it is not JSON
     */
    CompletionStage<byte[]> bytes() {
        Runnable completion;
        lock.lock();
        try {
            if (bytes != null) {
                return bytes;
            }
            claimed = true;
            bytes = new CompletableFuture<>();
            if (ended || failure != null) {
                completion = bytesCompletion();
            } else {
                deadline.arm();
                completion = () -> context.runOnContext(ignored -> response.resume());
            }
        } finally {
            lock.unlock();
        }
        completion.run();
        return bytes;
    }

    /**
     * The returned task must run without the lock, because the executor may have a lock of its own.
     */
    private Runnable bytesCompletion() {
        CompletableFuture<byte[]> target = bytes;
        if (failure != null) {
            Throwable cause = failure;
            return () -> executor.execute(() -> target.completeExceptionally(HttpProcessingException.of(cause)));
        }
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        chunks.forEach(chunk -> content.writeBytes(chunk.getBytes()));
        chunks.clear();
        return () -> executor.execute(() -> target.complete(content.toByteArray()));
    }

    InputStream stream() {
        lock.lock();
        try {
            claimed = true;
            deadline.disarm();
        } finally {
            lock.unlock();
        }
        return new BodyInputStream();
    }

    /**
     * Drops the connection when nobody asked for the body. A body that was asked for stays valid.
     */
    void closeIfUnclaimed() {
        if (!claimed) {
            abort();
        }
    }

    void abort() {
        abort(new IOException("The response was closed"));
    }

    private void abort(Throwable cause) {
        boolean unfinished;
        lock.lock();
        try {
            unfinished = !ended && failure == null;
            chunks.clear();
        } finally {
            lock.unlock();
        }
        if (unfinished) {
            end(cause);
            response.request().reset();
        }
    }

    /**
     * @return the next chunk, or null at the end of the body
     */
    private Buffer take() throws IOException {
        lock.lock();
        try {
            long remaining = readTimeout.toNanos();
            while (chunks.isEmpty() && !ended && failure == null) {
                if (readTimeout.isZero()) {
                    changed.await();
                } else if (remaining > 0) {
                    remaining = changed.awaitNanos(remaining);
                } else {
                    abort(deadline.exception());
                }
            }
            Buffer chunk = chunks.poll();
            if (chunk == null && failure != null) {
                throw new IOException("The response body could not be read: " + failure.getMessage(), failure);
            }
            fetchMore();
            return chunk;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted while waiting for the response body");
        } finally {
            lock.unlock();
        }
    }

    private void fetchMore() {
        if (++taken >= WINDOW / 2 && !ended) {
            int amount = taken;
            taken = 0;
            context.runOnContext(ignored -> response.fetch(amount));
        }
    }

    private final class BodyInputStream extends InputStream {

        private Buffer chunk = Buffer.buffer();
        private int position;
        private boolean closed;

        @Override
        public int read() throws IOException {
            byte[] single = new byte[1];
            return read(single, 0, 1) < 0 ? -1 : single[0] & 0xFF;
        }

        @Override
        public int read(byte[] target, int offset, int length) throws IOException {
            if (closed) {
                throw new IOException("The stream is closed");
            }
            if (length == 0) {
                return 0;
            }
            while (available() == 0) {
                if (Context.isOnEventLoopThread()) {
                    throw new IOException("The response body cannot be read on an event loop thread");
                }
                Buffer next = take();
                if (next == null) {
                    return -1;
                }
                chunk = next;
                position = 0;
            }
            int count = Math.min(length, available());
            chunk.getBytes(position, position + count, target, offset);
            position += count;
            return count;
        }

        @Override
        public int available() {
            return chunk.length() - position;
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                abort();
            }
        }
    }
}
