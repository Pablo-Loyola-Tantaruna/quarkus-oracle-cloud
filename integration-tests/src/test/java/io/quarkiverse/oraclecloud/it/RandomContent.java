package io.quarkiverse.oraclecloud.it;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;

/**
 * The same bytes every time, made while they are read.
 */
class RandomContent extends InputStream {

    private final Random random = new Random(59663);
    private final byte[] block = new byte[8192];
    private long remaining;
    private int position = block.length;

    RandomContent(long length) {
        this.remaining = length;
    }

    @Override
    public int read() throws IOException {
        byte[] single = new byte[1];
        return read(single, 0, 1) < 0 ? -1 : single[0] & 0xff;
    }

    @Override
    public int read(byte[] target, int offset, int length) {
        if (remaining == 0) {
            return -1;
        }
        if (position == block.length) {
            random.nextBytes(block);
            position = 0;
        }
        int count = (int) Math.min(Math.min(length, block.length - position), remaining);
        System.arraycopy(block, position, target, offset, count);
        position += count;
        remaining -= count;
        return count;
    }
}
