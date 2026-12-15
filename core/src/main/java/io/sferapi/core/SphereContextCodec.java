package io.sferapi.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

/** Experimental arithmetic coding of sphere ranks with current-vertex contexts. */
final class SphereContextCodec {
    private static final int CONTEXTS = SphereRouteTransform.SYMBOL_COUNT + 1;
    private static final int INITIAL_CONTEXT = SphereRouteTransform.SYMBOL_COUNT;
    private static final int MINIMUM_MATCH = 4;

    private SphereContextCodec() {
    }

    static byte[] compress(byte[] input, int mapId) {
        return compress(input, mapId, false);
    }

    static byte[] compressMatches(byte[] input, int mapId) {
        return compress(input, mapId, true);
    }

    static byte[] decompress(byte[] input, int mapId, int originalSize) throws IOException {
        return decompress(input, mapId, originalSize, false);
    }

    static byte[] decompressMatches(byte[] input, int mapId, int originalSize) throws IOException {
        return decompress(input, mapId, originalSize, true);
    }

    private static byte[] compress(byte[] input, int mapId, boolean allowMatches) {
        if (input.length == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] ranks = createTables(SphereRouteTransform.SYMBOL_COUNT);
        FrequencyTable[] decisions = allowMatches ? createTables(2) : null;
        MatchFinder matchFinder = allowMatches ? new MatchFinder(input) : null;
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        int current = -1;
        int position = 0;

        while (position < input.length) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            Match match = allowMatches ? matchFinder.find(position) : null;
            if (match != null) {
                encoder.encode(decisions[context], 1);
                encoder.encodeGamma(match.distance());
                encoder.encodeGamma(match.length() - MINIMUM_MATCH + 1);
                for (int offset = 0; offset < match.length(); offset++) {
                    int target = Byte.toUnsignedInt(input[position + offset]);
                    current = advance(current, target, orders);
                }
                matchFinder.insert(position, match.length());
                position += match.length();
                continue;
            }

            int target = Byte.toUnsignedInt(input[position]);
            if (allowMatches) {
                encoder.encode(decisions[context], 0);
                matchFinder.insert(position);
            }
            int rank = current < 0
                    ? target
                    : SphereRouteTransform.rankAndPromote(orders[current], target);
            encoder.encode(ranks[context], rank);
            current = target;
            position++;
        }
        return encoder.finish();
    }

    private static byte[] decompress(
            byte[] input,
            int mapId,
            int originalSize,
            boolean allowMatches
    ) throws IOException {
        if (originalSize == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] ranks = createTables(SphereRouteTransform.SYMBOL_COUNT);
        FrequencyTable[] decisions = allowMatches ? createTables(2) : null;
        ArithmeticDecoder decoder = new ArithmeticDecoder(input);
        byte[] output = new byte[originalSize];
        int current = -1;
        int position = 0;

        while (position < originalSize) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            if (allowMatches && decoder.decode(decisions[context]) == 1) {
                int distance = Math.toIntExact(decoder.decodeGamma());
                long decodedLength = decoder.decodeGamma() + MINIMUM_MATCH - 1L;
                if (distance > position || decodedLength > originalSize - position) {
                    throw new IOException("Sphere match exceeds the restored output");
                }
                int length = (int) decodedLength;
                for (int offset = 0; offset < length; offset++) {
                    int target = Byte.toUnsignedInt(output[position - distance]);
                    output[position++] = (byte) target;
                    current = advance(current, target, orders);
                }
                continue;
            }

            int rank = decoder.decode(ranks[context]);
            int target;
            if (current < 0) {
                target = rank;
            } else {
                target = orders[current][rank];
                SphereRouteTransform.promote(orders[current], rank);
            }
            output[position++] = (byte) target;
            current = target;
        }
        return output;
    }

    private static int advance(int current, int target, int[][] orders) {
        if (current >= 0) {
            SphereRouteTransform.rankAndPromote(orders[current], target);
        }
        return target;
    }

    private static FrequencyTable[] createTables(int symbols) {
        FrequencyTable[] tables = new FrequencyTable[CONTEXTS];
        Arrays.setAll(tables, ignored -> new FrequencyTable(symbols));
        return tables;
    }

    private record Match(int distance, int length) {
    }

    /** Bounded hash-chain search over the original byte stream. */
    private static final class MatchFinder {
        private static final int HASH_SIZE = 65_536;
        private static final int MAXIMUM_CANDIDATES = 16;

        private final byte[] input;
        private final int[] heads = new int[HASH_SIZE];
        private final int[] previous;

        private MatchFinder(byte[] input) {
            this.input = input;
            this.previous = new int[input.length];
            Arrays.fill(heads, -1);
            Arrays.fill(previous, -1);
        }

        private Match find(int position) {
            if (position + MINIMUM_MATCH > input.length) {
                return null;
            }
            int hash = hash(position);
            Match best = null;
            int bestSaving = 0;
            int candidate = heads[hash];
            for (int depth = 0; candidate >= 0 && depth < MAXIMUM_CANDIDATES; depth++) {
                if (matchesAt(position, candidate)) {
                    int length = MINIMUM_MATCH;
                    while (position + length < input.length
                            && input[candidate + length] == input[position + length]) {
                        length++;
                    }
                    int distance = position - candidate;
                    int cost = 1 + gammaBits(distance) + gammaBits(length - MINIMUM_MATCH + 1);
                    int saving = length * 4 - cost;
                    if (saving > bestSaving) {
                        bestSaving = saving;
                        best = new Match(distance, length);
                    }
                }
                candidate = previous[candidate];
            }
            return best;
        }

        private void insert(int position) {
            insert(position, 1);
        }

        private void insert(int position, int length) {
            for (int offset = 0; offset < length; offset++) {
                int current = position + offset;
                if (current + MINIMUM_MATCH > input.length) {
                    continue;
                }
                int hash = hash(current);
                previous[current] = heads[hash];
                heads[hash] = current;
            }
        }

        private int hash(int position) {
            int value = (Byte.toUnsignedInt(input[position]) << 24)
                    | (Byte.toUnsignedInt(input[position + 1]) << 16)
                    | (Byte.toUnsignedInt(input[position + 2]) << 8)
                    | Byte.toUnsignedInt(input[position + 3]);
            return (value * 0x9E3779B1) >>> 16;
        }

        private boolean matchesAt(int position, int candidate) {
            for (int offset = 0; offset < MINIMUM_MATCH; offset++) {
                if (input[position + offset] != input[candidate + offset]) {
                    return false;
                }
            }
            return true;
        }

        private static int gammaBits(int value) {
            return 2 * (31 - Integer.numberOfLeadingZeros(value)) + 1;
        }
    }

    /** Adaptive symbol distribution backed by a Fenwick tree. */
    private static final class FrequencyTable {
        private static final int INCREMENT = 8;
        private static final int MAXIMUM_TOTAL = 32_768;

        private final int symbols;
        private final boolean adaptive;
        private final int[] frequencies;
        private final int[] tree;
        private int total;

        private FrequencyTable(int symbols) {
            this(symbols, true);
        }

        private FrequencyTable(int symbols, boolean adaptive) {
            this.symbols = symbols;
            this.adaptive = adaptive;
            this.frequencies = new int[symbols];
            this.tree = new int[symbols + 1];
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
            for (int step = Integer.highestOneBit(symbols); step > 0; step >>>= 1) {
                int next = index + step;
                if (next <= symbols && tree[next] <= remaining) {
                    index = next;
                    remaining -= tree[next];
                }
            }
            return index;
        }

        private void update(int symbol) {
            if (!adaptive) {
                return;
            }
            if (total + INCREMENT > MAXIMUM_TOTAL) {
                rescale();
            }
            frequencies[symbol] += INCREMENT;
            total += INCREMENT;
            for (int index = symbol + 1; index <= symbols; index += index & -index) {
                tree[index] += INCREMENT;
            }
        }

        private void rescale() {
            for (int symbol = 0; symbol < symbols; symbol++) {
                frequencies[symbol] = (frequencies[symbol] + 1) >>> 1;
            }
            rebuild();
        }

        private void rebuild() {
            Arrays.fill(tree, 0);
            total = 0;
            for (int symbol = 0; symbol < symbols; symbol++) {
                tree[symbol + 1] = frequencies[symbol];
                total += frequencies[symbol];
            }
            for (int index = 1; index <= symbols; index++) {
                int parent = index + (index & -index);
                if (parent <= symbols) {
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
        private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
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

        private void encodeGamma(int value) {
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
        private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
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

        private long decodeGamma() throws IOException {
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
