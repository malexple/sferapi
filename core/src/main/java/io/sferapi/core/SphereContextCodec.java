package io.sferapi.core;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/** Experimental arithmetic coding of sphere ranks with current-vertex contexts. */
final class SphereContextCodec {
    private static final int CONTEXTS = SphereRouteTransform.SYMBOL_COUNT + 1;
    private static final int INITIAL_CONTEXT = SphereRouteTransform.SYMBOL_COUNT;

    private SphereContextCodec() {
    }

    static byte[] compress(byte[] input, int mapId) {
        if (input.length == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] frequencies = createTables();
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        int current = -1;

        for (byte value : input) {
            int target = Byte.toUnsignedInt(value);
            int context = current < 0 ? INITIAL_CONTEXT : current;
            int rank = current < 0
                    ? target
                    : SphereRouteTransform.rankAndPromote(orders[current], target);
            encoder.encode(frequencies[context], rank);
            current = target;
        }
        return encoder.finish();
    }

    static byte[] decompress(byte[] input, int mapId, int originalSize) {
        if (originalSize == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] frequencies = createTables();
        ArithmeticDecoder decoder = new ArithmeticDecoder(input);
        byte[] output = new byte[originalSize];
        int current = -1;

        for (int index = 0; index < originalSize; index++) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            int rank = decoder.decode(frequencies[context]);
            int target;
            if (current < 0) {
                target = rank;
            } else {
                target = orders[current][rank];
                SphereRouteTransform.promote(orders[current], rank);
            }
            output[index] = (byte) target;
            current = target;
        }
        return output;
    }

    private static FrequencyTable[] createTables() {
        FrequencyTable[] tables = new FrequencyTable[CONTEXTS];
        Arrays.setAll(tables, ignored -> new FrequencyTable());
        return tables;
    }

    /** Adaptive 256-symbol distribution backed by a Fenwick tree. */
    private static final class FrequencyTable {
        private static final int SYMBOLS = SphereRouteTransform.SYMBOL_COUNT;
        private static final int INCREMENT = 8;
        private static final int MAXIMUM_TOTAL = 32_768;

        private final int[] frequencies = new int[SYMBOLS];
        private final int[] tree = new int[SYMBOLS + 1];
        private int total;

        private FrequencyTable() {
            Arrays.fill(frequencies, 1);
            rebuild();
        }

        private int total() {
            return total;
        }

        private int cumulative(int symbol) {
            int sum = 0;
            for (int index = symbol; index > 0; index -= index & -index) {
                sum += tree[index];
            }
            return sum;
        }

        private int frequency(int symbol) {
            return frequencies[symbol];
        }

        private int find(int target) {
            int index = 0;
            int remaining = target;
            for (int step = SYMBOLS; step > 0; step >>>= 1) {
                int next = index + step;
                if (next <= SYMBOLS && tree[next] <= remaining) {
                    index = next;
                    remaining -= tree[next];
                }
            }
            return index;
        }

        private void update(int symbol) {
            if (total + INCREMENT > MAXIMUM_TOTAL) {
                rescale();
            }
            frequencies[symbol] += INCREMENT;
            total += INCREMENT;
            for (int index = symbol + 1; index <= SYMBOLS; index += index & -index) {
                tree[index] += INCREMENT;
            }
        }

        private void rescale() {
            for (int symbol = 0; symbol < SYMBOLS; symbol++) {
                frequencies[symbol] = (frequencies[symbol] + 1) >>> 1;
            }
            rebuild();
        }

        private void rebuild() {
            Arrays.fill(tree, 0);
            total = 0;
            for (int symbol = 0; symbol < SYMBOLS; symbol++) {
                tree[symbol + 1] = frequencies[symbol];
                total += frequencies[symbol];
            }
            for (int index = 1; index <= SYMBOLS; index++) {
                int parent = index + (index & -index);
                if (parent <= SYMBOLS) {
                    tree[parent] += tree[index];
                }
            }
        }
    }

    private static final class ArithmeticEncoder {
        private static final long MASK = 0xFFFFFFFFL;
        private static final long HALF = 0x80000000L;
        private static final long QUARTER = 0x40000000L;
        private static final long THREE_QUARTERS = 0xC0000000L;

        private final BitOutput output = new BitOutput();
        private long low;
        private long high = MASK;
        private int pending;

        private void encode(FrequencyTable frequencies, int symbol) {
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

        private byte[] finish() {
            pending++;
            emit(low < QUARTER ? 0 : 1);
            return output.finish();
        }
    }

    private static final class ArithmeticDecoder {
        private static final long MASK = 0xFFFFFFFFL;
        private static final long HALF = 0x80000000L;
        private static final long QUARTER = 0x40000000L;
        private static final long THREE_QUARTERS = 0xC0000000L;

        private final BitInput input;
        private long low;
        private long high = MASK;
        private long code;

        private ArithmeticDecoder(byte[] input) {
            this.input = new BitInput(input);
            for (int bit = 0; bit < 32; bit++) {
                code = (code << 1) | this.input.read();
            }
        }

        private int decode(FrequencyTable frequencies) {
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

    private static final class BitOutput {
        private final ByteArrayOutputStream output = new ByteArrayOutputStream();
        private int bits;
        private int used;

        private void write(int bit) {
            bits = (bits << 1) | bit;
            used++;
            if (used == 8) {
                output.write(bits);
                bits = 0;
                used = 0;
            }
        }

        private byte[] finish() {
            if (used != 0) {
                output.write(bits << (8 - used));
            }
            return output.toByteArray();
        }
    }

    private static final class BitInput {
        private final byte[] input;
        private int position;
        private int bits;
        private int remaining;

        private BitInput(byte[] input) {
            this.input = input;
        }

        private int read() {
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
}
