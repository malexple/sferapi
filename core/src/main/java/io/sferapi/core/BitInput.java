package io.sferapi.core;

final class BitInput {
    private final byte[] input;
    private int position;
    private int bits;
    private int remaining;

    BitInput(byte[] input) {
        this.input = input;
    }

    int read() {
        if (remaining == 0) {
            bits = position < input.length ? Byte.toUnsignedInt(input[position++]) : 0;
            remaining = 8;
        }
        int bit = bits >>> 7;
        bits = (bits << 1) & 0xFF;
        remaining--;
        return bit;
    }
}
