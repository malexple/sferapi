package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaCodecTest {
    @Test
    void recoversLcg16WithOnlyGeneratorParameters() throws Exception {
        byte[] input = lcg16(1 << 20, 20_077, 12_345, 0x4D53);

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(first, second, "encoding must be deterministic");
        assertTrue(first.length + SparCodec.HEADER_SIZE <= 100,
                "1 MiB LCG16 archive was " + (first.length + SparCodec.HEADER_SIZE) + " bytes");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));

        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_FORMULA);
        assertEquals(Codec.SPHERE_FORMULA, SparCodec.inspect(archive).codec());
        assertEquals(6, SparCodec.inspect(archive).codec().id());
        assertTrue(archive.length <= 100);
        assertArrayEquals(input, SparCodec.decompress(archive));
    }

    @Test
    void arithmeticResidualRepairsBrokenLcgAndLinearPredictions() throws Exception {
        byte[] lcg = lcg16(32_768, 20_077, 12_345, 73);
        lcg[100] ^= 0x55;
        lcg[20_001] ^= 0x23;

        byte[] sine = new byte[65_537];
        Random random = new Random(92);
        for (int index = 0; index < sine.length; index++) {
            sine[index] = (byte) (Math.round(127 + 100 * Math.sin(index / 80.0)) + random.nextInt(3) - 1);
        }
        for (byte[] input : Arrays.asList(lcg, sine)) {
            for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
                byte[] encoded = SphereFormulaCodec.compress(input, mapId);
                assertArrayEquals(input, SphereFormulaCodec.decompress(encoded, mapId, input.length),
                        "map=" + mapId);
            }
        }
    }

    @Test
    void periodAndLinearGeneratorsSurviveNoiseAndBlockBoundaries() throws Exception {
        byte[] pattern = new byte[131_073];
        Random random = new Random(93);
        byte[] template = new byte[37];
        for (int index = 0; index < template.length; index++) {
            template[index] = (byte) (index * 7 + 3);
        }
        for (int index = 0; index < pattern.length; index++) {
            pattern[index] = template[index % template.length];
            if (random.nextInt(97) == 0) {
                pattern[index] ^= 0x40;
            }
        }

        byte[] encoded = SphereFormulaCodec.compress(pattern, 0);
        assertArrayEquals(pattern, SphereFormulaCodec.decompress(encoded, 0, pattern.length));
        assertTrue(encoded.length < 10_000, "periodic payload was " + encoded.length + " bytes");
    }

    @Test
    void orbitUsesLowRankResidualAndBeatsPlainContext() throws Exception {
        int[] quaternion = quantizedQuaternion(0.113, 0.371, 0.922, 1.0);
        byte[] input = orbit(65_536, 0, quaternion, 0.03, new Random(95));

        byte[] formula = SphereFormulaCodec.compress(input, 0);
        byte[] context = SphereContextCodec.compress(input, 0);
        assertArrayEquals(formula, SphereFormulaCodec.compress(input, 0));
        assertArrayEquals(input, SphereFormulaCodec.decompress(formula, 0, input.length));
        assertArrayEquals(input, SphereFormulaCodec.decompress(formula, 0, input.length));
        assertEquals(7, Byte.toUnsignedInt(formula[4]),
                "one 64 KiB block must select the global-rank orbit family");
        assertTrue(formula.length < context.length * 4 / 5,
                "formula=" + formula.length + ", context=" + context.length);
        assertTrue(meanOrbitRank(input, 0) < 64.0);
    }

    @Test
    void wholeFileGlobalOrbitAvoidsModelRestartAcrossBlockBoundary() throws Exception {
        int[] quaternion = quantizedQuaternion(0.113, 0.371, 0.922, 1.0);
        byte[] input = orbit(131_072, 0, quaternion, 0.03, new Random(96));

        byte[] formula = SparCodec.compress(input, SparCodec.Mode.SPHERE_FORMULA);
        byte[] deflate = SparCodec.compress(input, SparCodec.Mode.DEFLATE);
        byte[] auto = SparCodec.compress(input, SparCodec.Mode.AUTO);

        assertEquals(Codec.SPHERE_FORMULA, SparCodec.inspect(formula).codec());
        assertEquals(1, Byte.toUnsignedInt(formula[SparCodec.HEADER_SIZE]),
                "global orbit must use one whole-file block");
        assertTrue(formula.length < deflate.length,
                "formula=" + formula.length + ", deflate=" + deflate.length);
        assertEquals(Codec.SPHERE_FORMULA, SparCodec.inspect(auto).codec());
        assertArrayEquals(input, SparCodec.decompress(auto));
    }

    @Test
    void randomDataFallsBackAndAutoCannotRegress() throws Exception {
        byte[] input = new byte[65_536];
        new Random(94).nextBytes(input);
        byte[] formula = SparCodec.compress(input, SparCodec.Mode.SPHERE_FORMULA);
        byte[] auto = SparCodec.compress(input, SparCodec.Mode.AUTO);

        assertArrayEquals(input, SparCodec.decompress(formula));
        assertArrayEquals(input, SparCodec.decompress(auto));
        assertTrue(auto.length <= formula.length);
        assertTrue(auto.length <= input.length + SparCodec.HEADER_SIZE);
        assertEquals(Codec.RAW, SparCodec.inspect(auto).codec());
    }

    @Test
    void roundTripsTinyEmptyAndOddBlockInputs() throws Exception {
        int[] sizes = {0, 1, 2, 3, 23, 24, 25, 65_535, 65_536, 65_537};
        for (int size : sizes) {
            byte[] input = new byte[size];
            new Random(1000 + size).nextBytes(input);
            byte[] encoded = SphereFormulaCodec.compress(input, 0);
            assertArrayEquals(input, SphereFormulaCodec.decompress(encoded, 0, size), "size=" + size);
        }
    }

    @Test
    void rejectsCorruptTruncatedAndTrailingFormulaPayloads() throws Exception {
        byte[] archive = SparCodec.compress(lcg16(4096, 20_077, 12_345, 9),
                SparCodec.Mode.SPHERE_FORMULA);
        byte[] unknownFamily = archive.clone();
        unknownFamily[SparCodec.HEADER_SIZE + 3] = 99;
        assertThrows(IOException.class, () -> SparCodec.decompress(unknownFamily));

        byte[] truncated = Arrays.copyOf(archive, archive.length - 1);
        assertThrows(IOException.class, () -> SparCodec.decompress(truncated));

        byte[] trailing = Arrays.copyOf(archive, archive.length + 1);
        trailing[16] = 0;
        trailing[17] = 0;
        trailing[18] = 0;
        trailing[19] = 0;
        int stored = trailing.length - SparCodec.HEADER_SIZE;
        for (int index = 0; index < 8; index++) {
            trailing[16 + index] = (byte) (stored >>> (56 - 8 * index));
        }
        assertThrows(IOException.class, () -> SparCodec.decompress(trailing));
    }

    private static byte[] lcg16(int bytes, int a, int b, int seed) {
        if ((bytes & 1) != 0) {
            throw new IllegalArgumentException("Even size required");
        }
        byte[] result = new byte[bytes];
        int state = seed;
        for (int position = 0; position < bytes; position += 2) {
            result[position] = (byte) (state >>> 8);
            result[position + 1] = (byte) state;
            state = (a * state + b) & 0xFFFF;
        }
        return result;
    }

    private static int[] quantizedQuaternion(double x, double y, double z, double angle) {
        double norm = Math.sqrt(x * x + y * y + z * z);
        double sine = Math.sin(angle / 2.0);
        double[] values = {Math.cos(angle / 2.0), x / norm * sine, y / norm * sine, z / norm * sine};
        int[] result = new int[4];
        for (int index = 0; index < 4; index++) {
            result[index] = (int) Math.round(values[index] * 32_767);
        }
        return result;
    }

    private static byte[] orbit(int length, int mapId, int[] quaternion, double noise, Random random) {
        assertEquals(4, quaternion.length);
        SphereFixedGeometry.Geometry geometry = SphereFixedGeometry.geometry(mapId);
        byte[] result = new byte[length];
        int current = 17;
        result[0] = (byte) current;
        for (int position = 1; position < length; position++) {
            current = random.nextDouble() < noise
                    ? random.nextInt(SphereRouteTransform.SYMBOL_COUNT)
                    : SphereFixedGeometry.nearest(quaternion, current, geometry.coordinates());
            result[position] = (byte) current;
        }
        return result;
    }

    private static double meanOrbitRank(byte[] input, int mapId) {
        SphereFixedGeometry.Geometry geometry = SphereFixedGeometry.geometry(mapId);
        int[] quaternion = HornRotation.fit(input, 0, input.length, geometry.coordinates());
        int[][] orders = geometry.initialOrders();
        long rankSum = 0;
        int current = Byte.toUnsignedInt(input[0]);
        for (int position = 1; position < input.length; position++) {
            int predicted = SphereFixedGeometry.nearest(quaternion, current, geometry.coordinates());
            int actual = Byte.toUnsignedInt(input[position]);
            rankSum += SphereRouteTransform.rankAndPromote(orders[predicted], actual);
            current = actual;
        }
        return (double) rankSum / (input.length - 1);
    }
}
