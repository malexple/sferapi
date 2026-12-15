package io.sferapi.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Reversible adaptive route transform over 256 byte-valued vertices on a sphere.
 *
 * <p>The initial vertex placement is seeded by pi. Each current vertex owns an
 * independently move-to-front-adjusted list of destinations. A byte is therefore
 * represented by the rank of the next vertex, not by a floating-point coordinate.</p>
 */
public final class SphereRouteTransform {
    static final int SYMBOL_COUNT = 256;
    static final int MAP_COUNT = 4;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    /** Immutable byte-to-point mapping used by both the codec and visualizations. */
    public record Vertex(int symbol, double x, double y, double z) {
    }

    /**
     * Complete measurements for one reversible route. Entropy values are empirical
     * zero-order and current-byte-conditioned estimates, not a proposed bitstream.
     */
    public record RouteMetrics(
            int mapId,
            int inputBytes,
            int routeBytes,
            int routeDeflateBytes,
            long rankSum,
            int maximumRank,
            double sourceEntropyBits,
            double rankEntropyBits,
            double sourceConditionalEntropyBits,
            double rankConditionalEntropyBits,
            long[] rankHistogram
    ) {
        public RouteMetrics {
            rankHistogram = rankHistogram.clone();
        }

        @Override
        public long[] rankHistogram() {
            return rankHistogram.clone();
        }

        public double meanRank() {
            return inputBytes == 0 ? 0.0 : (double) rankSum / inputBytes;
        }

        public double sourceEntropyBitsPerByte() {
            return bitsPerInputByte(sourceEntropyBits);
        }

        public double rankEntropyBitsPerByte() {
            return bitsPerInputByte(rankEntropyBits);
        }

        public double sourceConditionalEntropyBitsPerByte() {
            return bitsPerInputByte(sourceConditionalEntropyBits);
        }

        public double rankConditionalEntropyBitsPerByte() {
            return bitsPerInputByte(rankConditionalEntropyBits);
        }

        public double leb128BitsPerByte() {
            return bitsPerInputByte(routeBytes * 8.0);
        }

        public double deflateBitsPerByte() {
            return bitsPerInputByte(routeDeflateBytes * 8.0);
        }

        /** Nearest-rank percentile over the encoded ranks, including the first byte. */
        public int percentile(double fraction) {
            if (fraction < 0.0 || fraction > 1.0) {
                throw new IllegalArgumentException("Percentile must be in range 0..1");
            }
            if (inputBytes == 0) {
                return 0;
            }
            long target = Math.max(1L, (long) Math.ceil(fraction * inputBytes));
            long cumulative = 0;
            for (int rank = 0; rank < rankHistogram.length; rank++) {
                cumulative += rankHistogram[rank];
                if (cumulative >= target) {
                    return rank;
                }
            }
            throw new IllegalStateException("Rank histogram is inconsistent with input size");
        }

        public long ranksAtMost(int maximum) {
            if (maximum < 0 || maximum >= SYMBOL_COUNT) {
                throw new IllegalArgumentException("Rank must be in range 0..255");
            }
            long count = 0;
            for (int rank = 0; rank <= maximum; rank++) {
                count += rankHistogram[rank];
            }
            return count;
        }

        public double ranksAtMostPercent(int maximum) {
            return inputBytes == 0 ? 0.0 : 100.0 * ranksAtMost(maximum) / inputBytes;
        }

        private double bitsPerInputByte(double bits) {
            return inputBytes == 0 ? 0.0 : bits / inputBytes;
        }
    }

    private record Rank(int value, int nextOffset) {
    }

    private SphereRouteTransform() {
    }

    public static byte[] encode(byte[] input, int mapId) {
        return encode(input, mapId, null, null);
    }

    /** Measures the exact route produced by {@link #encode(byte[], int)}. */
    public static RouteMetrics measure(byte[] input, int mapId) {
        long[] rankHistogram = new long[SYMBOL_COUNT];
        long[][] rankContexts = new long[SYMBOL_COUNT + 1][SYMBOL_COUNT];
        byte[] route = encode(input, mapId, rankHistogram, rankContexts);
        long[] sourceHistogram = new long[SYMBOL_COUNT];
        long[][] sourceContexts = new long[SYMBOL_COUNT + 1][SYMBOL_COUNT];
        int previous = -1;
        for (byte value : input) {
            int target = Byte.toUnsignedInt(value);
            sourceHistogram[target]++;
            sourceContexts[previous < 0 ? SYMBOL_COUNT : previous][target]++;
            previous = target;
        }

        long rankSum = 0;
        int maximumRank = 0;
        for (int rank = 0; rank < SYMBOL_COUNT; rank++) {
            rankSum += rank * rankHistogram[rank];
            if (rankHistogram[rank] != 0) {
                maximumRank = rank;
            }
        }
        return new RouteMetrics(
                mapId,
                input.length,
                route.length,
                DeflateCodec.compress(route).length,
                rankSum,
                maximumRank,
                entropyBits(sourceHistogram, input.length),
                entropyBits(rankHistogram, input.length),
                conditionalEntropyBits(sourceContexts),
                conditionalEntropyBits(rankContexts),
                rankHistogram
        );
    }

    private static byte[] encode(
            byte[] input,
            int mapId,
            long[] rankHistogram,
            long[][] rankContexts
    ) {
        int[][] orders = initialOrders(mapId);
        ByteArrayOutputStream output = new ByteArrayOutputStream(input.length);
        int current = -1;

        for (byte value : input) {
            int target = Byte.toUnsignedInt(value);
            int context = current < 0 ? SYMBOL_COUNT : current;
            int rank = current < 0 ? target : rankAndPromote(orders[current], target);
            writeUnsignedVarInt(output, rank);
            if (rankHistogram != null) {
                rankHistogram[rank]++;
            }
            if (rankContexts != null) {
                rankContexts[context][rank]++;
            }
            current = target;
        }
        return output.toByteArray();
    }

    private static double conditionalEntropyBits(long[][] contexts) {
        double entropy = 0.0;
        for (long[] histogram : contexts) {
            long total = 0;
            for (long count : histogram) {
                total += count;
            }
            entropy += entropyBits(histogram, total);
        }
        return entropy;
    }

    private static double entropyBits(long[] histogram, long totalCount) {
        if (totalCount == 0) {
            return 0.0;
        }
        double entropy = 0.0;
        for (long count : histogram) {
            if (count != 0) {
                double probability = (double) count / totalCount;
                entropy -= count * (Math.log(probability) / Math.log(2.0));
            }
        }
        return entropy;
    }

    public static byte[] decode(byte[] route, int mapId, int originalSize) throws IOException {
        int[][] orders = initialOrders(mapId);
        byte[] output = new byte[originalSize];
        int cursor = 0;
        int current = -1;

        for (int index = 0; index < originalSize; index++) {
            Rank rank = readUnsignedVarInt(route, cursor);
            cursor = rank.nextOffset();
            if (rank.value() >= SYMBOL_COUNT) {
                throw new IOException("Sphere route rank is outside the alphabet");
            }

            int target;
            if (current < 0) {
                target = rank.value();
            } else {
                target = orders[current][rank.value()];
                promote(orders[current], rank.value());
            }
            output[index] = (byte) target;
            current = target;
        }

        if (cursor != route.length) {
            throw new IOException("Trailing bytes in sphere route payload");
        }
        return output;
    }

    /** Returns the immutable initial geometry for a map, in byte-symbol order. */
    public static List<Vertex> vertices(int mapId) {
        double[][] coordinates = coordinates(mapId);
        List<Vertex> vertices = new ArrayList<>(SYMBOL_COUNT);
        for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
            double[] point = coordinates[symbol];
            vertices.add(new Vertex(symbol, point[0], point[1], point[2]));
        }
        return List.copyOf(vertices);
    }

    static int[][] initialOrders(int mapId) {
        double[][] coordinates = coordinates(mapId);
        int[][] orders = new int[SYMBOL_COUNT][SYMBOL_COUNT];

        for (int current = 0; current < SYMBOL_COUNT; current++) {
            final int origin = current;
            Integer[] sorted = new Integer[SYMBOL_COUNT];
            for (int target = 0; target < SYMBOL_COUNT; target++) {
                sorted[target] = target;
            }
            Arrays.sort(sorted, (left, right) -> {
                int comparison = Double.compare(
                        distanceSquared(origin, left, coordinates),
                        distanceSquared(origin, right, coordinates));
                return comparison != 0 ? comparison : Integer.compare(left, right);
            });
            for (int index = 0; index < SYMBOL_COUNT; index++) {
                orders[current][index] = sorted[index];
            }
        }
        return orders;
    }

    private static double[][] coordinates(int mapId) {
        if (mapId < 0 || mapId > 255) {
            throw new IllegalArgumentException("Map id must fit in one unsigned byte");
        }

        long seed = PiHex.seed32(mapId * 8) ^ 0x9E3779B97F4A7C15L;
        SplittableRandom random = new SplittableRandom(seed);
        int[] symbols = new int[SYMBOL_COUNT];
        for (int symbol = 0; symbol < SYMBOL_COUNT; symbol++) {
            symbols[symbol] = symbol;
        }
        for (int index = SYMBOL_COUNT - 1; index > 0; index--) {
            int other = random.nextInt(index + 1);
            int temporary = symbols[index];
            symbols[index] = symbols[other];
            symbols[other] = temporary;
        }

        double[][] coordinates = new double[SYMBOL_COUNT][3];
        for (int index = 0; index < SYMBOL_COUNT; index++) {
            int symbol = symbols[index];
            double height = 1.0 - 2.0 * (index + 0.5) / SYMBOL_COUNT;
            double radius = Math.sqrt(1.0 - height * height);
            double angle = GOLDEN_ANGLE * index;
            coordinates[symbol][0] = radius * Math.cos(angle);
            coordinates[symbol][1] = radius * Math.sin(angle);
            coordinates[symbol][2] = height;
        }
        return coordinates;
    }

    private static double distanceSquared(int from, int to, double[][] coordinates) {
        double dx = coordinates[from][0] - coordinates[to][0];
        double dy = coordinates[from][1] - coordinates[to][1];
        double dz = coordinates[from][2] - coordinates[to][2];
        return dx * dx + dy * dy + dz * dz;
    }

    static int rankAndPromote(int[] order, int target) {
        int rank = 0;
        while (order[rank] != target) {
            rank++;
        }
        promote(order, rank);
        return rank;
    }

    static void promote(int[] order, int rank) {
        if (rank == 0) {
            return;
        }
        int target = order[rank];
        System.arraycopy(order, 0, order, 1, rank);
        order[0] = target;
    }

    private static void writeUnsignedVarInt(ByteArrayOutputStream output, int value) {
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            output.write((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.write(remaining);
    }

    private static Rank readUnsignedVarInt(byte[] input, int offset) throws IOException {
        int value = 0;
        int shift = 0;
        int cursor = offset;
        while (cursor < input.length && shift <= 14) {
            int next = Byte.toUnsignedInt(input[cursor++]);
            value |= (next & 0x7F) << shift;
            if ((next & 0x80) == 0) {
                return new Rank(value, cursor);
            }
            shift += 7;
        }
        throw new IOException("Truncated or oversized sphere rank at byte " + offset);
    }
}
