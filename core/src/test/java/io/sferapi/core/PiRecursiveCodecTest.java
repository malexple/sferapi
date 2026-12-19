package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiRecursiveCodecTest {
    @Test
    void hierarchicalCoordinatesUseBaseSectors() {
        assertArrayEquals(new int[] {0}, Base360Coordinates.coordinatesForTest(0, 360));
        assertArrayEquals(new int[] {359}, Base360Coordinates.coordinatesForTest(359, 360));
        assertArrayEquals(new int[] {1, 0}, Base360Coordinates.coordinatesForTest(360, 360));
        assertArrayEquals(new int[] {359, 359}, Base360Coordinates.coordinatesForTest(129_599, 360));
        assertArrayEquals(new int[] {1, 0, 0}, Base360Coordinates.coordinatesForTest(129_600, 360));
    }

    @Test
    void zeroChunksUseBoundedPiSignaturesAndRestoreTheirDeclaredLength() throws Exception {
        byte[] input = new byte[2048];
        PiRecursiveOptions options = new PiRecursiveOptions(512, 256, 2, 360);
        byte[] archive = SparCodec.compressPiRecursive(input, options);
        assertArrayEquals(archive, SparCodec.compressPiRecursive(input, options),
                "recursive pi encoding must be deterministic");

        assertArrayEquals(input, SparCodec.decompress(archive));
        assertEquals(Codec.PI_RECURSIVE, SparCodec.inspect(archive).codec());
        assertTrue(archive.length < 200, "zero archive was " + archive.length);
        PiRecursiveAnalysis analysis = SparCodec.analyzePiRecursive(archive);
        assertEquals(4, analysis.chunks().size());
        assertTrue(analysis.chunks().stream().allMatch(chunk -> chunk.method() == 1));
        assertTrue(analysis.chunks().stream().allMatch(chunk -> chunk.originalBytes() == 512));
    }

    @Test
    void chunkListRestoresOneLogicalFileInOrder() throws Exception {
        byte[] input = new byte[4097];
        new Random(20261219).nextBytes(input);
        PiRecursiveOptions options = new PiRecursiveOptions(256, 256, 2, 360);
        byte[] archive = SparCodec.compressPiRecursive(input, options);

        assertArrayEquals(input, SparCodec.decompress(archive));
        PiRecursiveAnalysis analysis = SparCodec.analyzePiRecursive(archive);
        assertEquals(17, analysis.chunks().size());
        for (int index = 0; index < 17; index++) {
            PiRecursiveAnalysis.Chunk chunk = analysis.chunks().get(index);
            assertEquals(index, chunk.index());
            assertEquals(index == 16 ? 1 : 256, chunk.originalBytes());
            assertEquals(0, chunk.method(), "dense random chunks must fall back to raw");
        }
    }

    @Test
    void tripleHashAndCollisionRankRecoverSmallNumericValues() throws Exception {
        for (int value = 0; value < 256; value++) {
            byte[] input = new byte[16];
            input[15] = (byte) value;
            PiRecursiveOptions options = new PiRecursiveOptions(16, 256, 0, 360);
            byte[] archive = SparCodec.compressPiRecursive(input, options);
            assertArrayEquals(input, SparCodec.decompress(archive), "value=" + value);
        }
    }

    @Test
    void forcedRecursiveCoordinateNodeRoundTripsAndReportsDepth() throws Exception {
        byte[] input = new byte[128];
        input[127] = 42;
        PiRecursiveOptions options = new PiRecursiveOptions(128, 256, 2, 360);
        byte[] payload = PiRecursiveCodec.compressForTest(input, options, true);

        assertArrayEquals(input, PiRecursiveCodec.decompress(payload, input.length));
        PiRecursiveAnalysis analysis = PiRecursiveCodec.analyze(payload, input.length);
        assertEquals(1, analysis.chunks().size());
        assertEquals(2, analysis.chunks().getFirst().method());
        assertEquals(0, analysis.chunks().getFirst().depth());
    }

    @Test
    void forcedRecursiveChainRoundTripsSeveralIterations() throws Exception {
        byte[] input = new byte[128];
        PiRecursiveOptions options = new PiRecursiveOptions(128, 256, 4, 360);
        byte[] payload = PiRecursiveCodec.compressForTest(input, options, true);

        assertArrayEquals(input, PiRecursiveCodec.decompress(payload, input.length));
        assertEquals(2, PiRecursiveCodec.analyze(payload, input.length).chunks().getFirst().method());
    }

    @Test
    void rejectsCorruptChunkAndNeverEntersGeneralAuto() throws Exception {
        byte[] input = new byte[512];
        byte[] archive = SparCodec.compressPiRecursive(input, new PiRecursiveOptions(512, 256, 2, 360));
        archive[archive.length - 1] ^= 1;
        assertThrows(java.io.IOException.class, () -> SparCodec.decompress(archive));

        byte[] text = "ordinary text ".repeat(100).getBytes(StandardCharsets.UTF_8);
        assertNotEquals(Codec.PI_RECURSIVE, SparCodec.inspect(SparCodec.compress(text)).codec());
    }
}
