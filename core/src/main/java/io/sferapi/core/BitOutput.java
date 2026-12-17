package io.sferapi.core;

import java.io.ByteArrayOutputStream;

final class BitOutput {
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private int bits;
    private int used;

    void write(int bit) {
        bits = (bits << 1) | bit;
        used++;
        if (used == 8) {
            output.write(bits);
            bits = 0;
            used = 0;
        }
    }

    byte[] finish() {
        if (used != 0) {
            output.write(bits << (8 - used));
        }
        return output.toByteArray();
    }
}
