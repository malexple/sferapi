package io.sferapi.core;

final class ArithmeticEncoder {
    private static final long MASK = 0xFFFFFFFFL;
    private static final long HALF = 0x80000000L;
    private static final long QUARTER = 0x40000000L;
    private static final long THREE_QUARTERS = 0xC0000000L;

    private final BitOutput output = new BitOutput();
    private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
    private long low;
    private long high = MASK;
    private int pending;

    void encode(FrequencyTable frequencies, int symbol) {
        long total = frequencies.total();
        long cumulative = frequencies.cumulative(symbol);
        long range = high - low + 1;
        long oldLow = low;
        long newHigh = oldLow + range * (cumulative + frequencies.frequency(symbol)) / total - 1;
        low = oldLow + range * cumulative / total;
        high = newHigh;
        frequencies.update(symbol);
        normalize();
    }

    void encodeGamma(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Elias gamma requires a positive integer");
        }
        int highestBit = 31 - Integer.numberOfLeadingZeros(value);
        for (int bit = 0; bit < highestBit; bit++) {
            encode(uniformBinary, 0);
        }
        for (int bit = highestBit; bit >= 0; bit--) {
            encode(uniformBinary, (value >>> bit) & 1);
        }
    }

    private void normalize() {
        while (true) {
            if (high < HALF) {
                emit(0);
            } else if (low >= HALF) {
                emit(1);
                low -= HALF;
                high -= HALF;
            } else if (low >= QUARTER && high < THREE_QUARTERS) {
                pending++;
                low -= QUARTER;
                high -= QUARTER;
            } else {
                break;
            }
            low = (low << 1) & MASK;
            high = ((high << 1) | 1) & MASK;
        }
    }

    private void emit(int bit) {
        output.write(bit);
        while (pending > 0) {
            output.write(1 - bit);
            pending--;
        }
    }

    byte[] finish() {
        pending++;
        emit(low < QUARTER ? 0 : 1);
        return output.finish();
    }
}
