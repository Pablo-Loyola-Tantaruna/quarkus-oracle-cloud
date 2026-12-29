package io.quarkiverse.oraclecloud.http.runtime;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpClientRequest;

/**
 * Sends a stream one chunk at a time. The next chunk is read only after the previous one was written to the connection, and
 * no thread is kept in between. The stream is not closed, because it belongs to the caller.
 */
class RequestBodySender {

    private static final int CHUNK_SIZE = 64 * 1024;

    private final HttpClientRequest request;
    private final InputStream body;
    private final long length;
    private final Executor executor;
    private final Deadline deadline;
    private final Consumer<Throwable> onFailure;
    private final CompletableFuture<Void> released = new CompletableFuture<>();
    private byte[] chunk;
    private long sent;
    private boolean started;
    private boolean reading;
    private boolean stopped;
    private boolean complete;

    RequestBodySender(HttpClientRequest request, InputStream body, long length, Executor executor, Deadline deadline,
            Consumer<Throwable> onFailure) {
        this.request = request;
        this.body = body;
        this.length = length;
        this.executor = executor;
        this.deadline = deadline;
        this.onFailure = onFailure;
    }

    synchronized void start() {
        if (started || stopped) {
            return;
        }
        started = true;
        if (length == 0) {
            finish(Buffer.buffer());
        } else {
            readNext();
        }
    }

    synchronized boolean isComplete() {
        return complete;
    }

    /**
     * @return completes when no thread reads the stream anymore
     */
    synchronized CompletionStage<Void> stop() {
        stopped = true;
        if (!reading) {
            released.complete(null);
        }
        return released;
    }

    /**
     * The deadline also covers the time until the executor runs the task, because a caller that was interrupted no longer
     * runs any.
     */
    private void readNext() {
        deadline.arm();
        executor.execute(this::readAndSend);
    }

    private void readAndSend() {
        synchronized (this) {
            if (stopped) {
                return;
            }
            reading = true;
        }
        deadline.disarm();
        int count = 0;
        Throwable failure = null;
        try {
            if (chunk == null) {
                chunk = new byte[CHUNK_SIZE];
            }
            count = body.read(chunk, 0, length < 0 ? CHUNK_SIZE : (int) Math.min(CHUNK_SIZE, length - sent));
        } catch (IOException | RuntimeException e) {
            failure = e;
        }
        synchronized (this) {
            reading = false;
            if (stopped) {
                released.complete(null);
                return;
            }
        }
        if (failure == null && count < 0 && sent < length) {
            failure = new EOFException("The request body ended after " + sent + " of " + length + " bytes");
        }
        if (failure == null) {
            send(count);
        } else {
            onFailure.accept(failure);
        }
    }

    private void send(int count) {
        if (count < 0) {
            finish(Buffer.buffer());
            return;
        }
        Buffer buffer = Buffer.buffer(count).appendBytes(chunk, 0, count);
        sent += count;
        if (sent == length) {
            finish(buffer);
        } else {
            deadline.arm();
            request.write(buffer).onComplete(ignored -> readNext(), onFailure::accept);
        }
    }

    private synchronized void finish(Buffer last) {
        complete = true;
        deadline.arm();
        request.end(last);
    }
}
