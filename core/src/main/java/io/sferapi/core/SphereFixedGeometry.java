package io.sferapi.core;

import java.util.Arrays;
import java.util.SplittableRandom;

/** Integer-only sphere geometry and quaternion prediction for the formula decoder. */
final class SphereFixedGeometry {
    static final int SCALE = 32_768;
    private static final int ANGLE_SCALE = 1 << 30;
    private static final int GOLDEN_COS = -791_743_804;
    private static final int GOLDEN_SIN = 725_302_181;
    private static final long SHUFFLE_XOR = 0x9E3779B97F4A7C15L;
    private static final long[] MAP_SEEDS = {
            0x243F6A88L ^ SHUFFLE_XOR,
            0x85A308D3L ^ SHUFFLE_XOR,
            0x13198A2EL ^ SHUFFLE_XOR,
            0x03707344L ^ SHUFFLE_XOR
    };

    private SphereFixedGeometry() {
    }

    static Geometry geometry(int mapId) {
        if (mapId < 0 || mapId >= MAP_SEEDS.length) {
            throw new IllegalArgumentException("Formula mode supports sphere maps 0..3");
        }
        int[][] coordinates = coordinates(mapId);
        return new Geometry(coordinates, initialOrders(coordinates));
    }

    static int nearest(int[] quaternion, int current, int[][] coordinates) {
        int[] rotated = rotate(quaternion, coordinates[current]);
        int best = 0;
        long bestDistance = Long.MAX_VALUE;
        for (int symbol = 0; symbol < coordinates.length; symbol++) {
            long dx = (long) rotated[0] - coordinates[symbol][0];
            long dy = (long) rotated[1] - coordinates[symbol][1];
            long dz = (long) rotated[2] - coordinates[symbol][2];
            long distance = dx * dx + dy * dy + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = symbol;
            }
        }
        return best;
    }

    /** Quaternion rotation in Q15. All rounding is explicit and mirrored by encoder/decoder. */
    static int[] rotate(int[] q, int[] v) {
        int tx = 2 * roundShift((long) q[2] * v[2] - (long) q[3] * v[1], 15);
        int ty = 2 * roundShift((long) q[3] * v[0] - (long) q[1] * v[2], 15);
        int tz = 2 * roundShift((long) q[1] * v[1] - (long) q[2] * v[0], 15);

        int x = v[0] + roundShift((long) q[0] * tx, 15)
                + roundShift((long) q[2] * tz - (long) q[3] * ty, 15);
        int y = v[1] + roundShift((long) q[0] * ty, 15)
                + roundShift((long) q[3] * tx - (long) q[1] * tz, 15);
        int z = v[2] + roundShift((long) q[0] * tz, 15)
                + roundShift((long) q[1] * ty - (long) q[2] * tx, 15);
        return new int[] {x, y, z};
    }

    static int roundShift(long value, int bits) {
        long half = 1L << (bits - 1);
        return (int) (value >= 0 ? (value + half) >> bits : -((-value + half) >> bits));
    }

    private static int[][] coordinates(int mapId) {
        int[] symbols = new int[SphereRouteTransform.SYMBOL_COUNT];
        for (int symbol = 0; symbol < symbols.length; symbol++) {
            symbols[symbol] = symbol;
        }
        SplittableRandom random = new SplittableRandom(MAP_SEEDS[mapId]);
        for (int index = symbols.length - 1; index > 0; index--) {
            int other = random.nextInt(index + 1);
            int temporary = symbols[index];
            symbols[index] = symbols[other];
            symbols[other] = temporary;
        }

        int[][] coordinates = new int[SphereRouteTransform.SYMBOL_COUNT][3];
        int cosine = ANGLE_SCALE;
        int sine = 0;
        for (int index = 0; index < SphereRouteTransform.SYMBOL_COUNT; index++) {
            int z = (SphereRouteTransform.SYMBOL_COUNT - 1 - 2 * index) * (SCALE / 256);
            long radiusSquared = (1L << 30) - (long) z * z;
            int radius = roundedSquareRoot(radiusSquared);
            int symbol = symbols[index];
            coordinates[symbol][0] = roundShift((long) radius * cosine, 30);
            coordinates[symbol][1] = roundShift((long) radius * sine, 30);
            coordinates[symbol][2] = z;

            int nextCosine = roundShift((long) cosine * GOLDEN_COS - (long) sine * GOLDEN_SIN, 30);
            sine = roundShift((long) sine * GOLDEN_COS + (long) cosine * GOLDEN_SIN, 30);
            cosine = nextCosine;
        }
        return coordinates;
    }

    private static int[][] initialOrders(int[][] coordinates) {
        int[][] orders = new int[SphereRouteTransform.SYMBOL_COUNT][SphereRouteTransform.SYMBOL_COUNT];
        for (int current = 0; current < orders.length; current++) {
            Integer[] sorted = new Integer[SphereRouteTransform.SYMBOL_COUNT];
            for (int target = 0; target < sorted.length; target++) {
                sorted[target] = target;
            }
            final int origin = current;
            Arrays.sort(sorted, (left, right) -> {
                int comparison = Long.compare(distanceSquared(origin, left, coordinates),
                        distanceSquared(origin, right, coordinates));
                return comparison != 0 ? comparison : Integer.compare(left, right);
            });
            for (int index = 0; index < sorted.length; index++) {
                orders[current][index] = sorted[index];
            }
        }
        return orders;
    }

    private static long distanceSquared(int from, int to, int[][] coordinates) {
        long dx = (long) coordinates[from][0] - coordinates[to][0];
        long dy = (long) coordinates[from][1] - coordinates[to][1];
        long dz = (long) coordinates[from][2] - coordinates[to][2];
        return dx * dx + dy * dy + dz * dz;
    }

    private static int roundedSquareRoot(long value) {
        long remainder = value;
        long root = 0;
        long bit = 1L << 30;
        while (bit > remainder) {
            bit >>>= 2;
        }
        while (bit != 0) {
            if (remainder >= root + bit) {
                remainder -= root + bit;
                root = (root >>> 1) + bit;
            } else {
                root >>>= 1;
            }
            bit >>>= 2;
        }
        long lower = root * root;
        long upper = (root + 1) * (root + 1);
        return (int) (value - lower > upper - value ? root + 1 : root);
    }

    record Geometry(int[][] coordinates, int[][] initialOrders) {
    }
}
