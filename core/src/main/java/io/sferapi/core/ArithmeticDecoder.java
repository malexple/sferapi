package io.sferapi.core;

import java.io.IOException;

final class ArithmeticDecoder {
    private static final long MASK = 0xFFFFFFFFL;
    private static final long HALF = 0x80000000L;
    private static final long QUARTER = 0x40000000L;
    private static final long THREE_QUARTERS = 0xC0000000L;

    private final BitInput input;
    private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
    private long low;
    private long high = MASK;
    private long code;

    ArithmeticDecoder(byte[] input) {
        this.input = new BitInput(input);
        for (int bit = 0; bit < 32; bit++) {
            code = (code << 1) | this.input.read();
        }
    }

    int decode(FrequencyTable frequencies) {
        long total = frequencies.total();
        long range = high - low + 1;
        long scaled = ((code - low + 1) * total - 1) / range;
        int symbol = frequencies.find(Math.toIntExact(scaled));
        long cumulative = frequencies.cumulative(symbol);
        long oldLow = low;
        long newHigh = oldLow + range * (cumulative + frequencies.frequency(symbol)) / total - 1;
        low = oldLow + range * cumulative / total;
        high = newHigh;
        frequencies.update(symbol);
        normalize();
        return symbol;
    }

    long decodeGamma() throws IOException {
        int leadingZeros = 0;
        while (decode(uniformBinary) == 0) {
            leadingZeros++;
            if (leadingZeros > 30) {
                throw new IOException("Oversized Elias gamma value in sphere match");
            }
        }
        long value = 1;
        for (int bit = 0; bit < leadingZeros; bit++) {
            value = (value << 1) | decode(uniformBinary);
        }
        return value;
    }

    private void normalize() {
        while (true) {
            if (high < HALF) {
                // No subtraction: both ends are already in the lower half.
            } else if (low >= HALF) {
                low -= HALF;
                high -= HALF;
                code -= HALF;
            } else if (low >= QUARTER && high < THREE_QUARTERS) {
                low -= QUARTER;
                high -= QUARTER;
                code -= QUARTER;
            } else {
                break;
            }
            low = (low << 1) & MASK;
            high = ((high << 1) | 1) & MASK;
            code = ((code << 1) & MASK) | input.read();
        }
    }
}
