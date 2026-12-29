package io.quarkiverse.oraclecloud.http.runtime;

import java.io.IOException;
import java.io.InputStream;

/**
 * Produces a body of any size without holding it. Every byte depends on its position, so a lost or repeated chunk shows.
 */
class PatternInputStream extends InputStream {

    private final long size;
    private long position;

    PatternInputStream(long size) {
        this.size = size;
    }

    static byte at(long position) {
        return (byte) (position * 31 + (position >>> 13));
    }

    static long countMatching(InputStream content) throws IOException {
        byte[] buffer = new byte[32 * 1024];
        long position = 0;
        for (int count = content.read(buffer); count >= 0; count = content.read(buffer)) {
            for (int i = 0; i < count; i++) {
                if (buffer[i] != at(position)) {
                    throw new AssertionError("Wrong byte at " + position);
                }
                position++;
            }
        }
        return position;
    }

    @Override
    public int read() {
        return position == size ? -1 : at(position++) & 0xFF;
    }

    @Override
    public int read(byte[] target, int offset, int length) {
        if (position == size) {
            return -1;
        }
        int count = (int) Math.min(length, size - position);
        for (int i = 0; i < count; i++) {
            target[offset + i] = at(position++);
        }
        return count;
    }
}
