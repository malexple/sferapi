package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SparCodecTest {
    private static final byte[] TEXT = ("SferaPi is a research codec. "
            + "The sphere predicts routes, the residual preserves exact data. "
            + "Сфера и число π образуют общий адаптивный словарь. ").repeat(40)
            .getBytes(StandardCharsets.UTF_8);

    private static byte[] fixedWidthCsv(int rows) {
        StringBuilder builder = new StringBuilder(rows * 32);
        Random random = new Random(42);
        for (int row = 0; row < rows; row++) {
            builder.append(String.format("%06d,%08.3f,sensor-%02d,%s%n",
                    row, random.nextDouble() * 100.0, row % 16, (row & 1) == 0 ? "OK  " : "WARN"));
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] randomBlockTwice(int blockSize, long seed) {
        byte[] block = new byte[blockSize];
        new Random(seed).nextBytes(block);
        byte[] doubled = new byte[blockSize * 2];
        System.arraycopy(block, 0, doubled, 0, blockSize);
        System.arraycopy(block, 0, doubled, blockSize, blockSize);
        return doubled;
    }

    @Test
    void roundTripsEveryMode() throws Exception {
        for (SparCodec.Mode mode : SparCodec.Mode.values()) {
            if (mode == SparCodec.Mode.PI_TOR_WINDOW) {
                continue; // Explicit bounded-window experiment: arbitrary input is intentionally rejected.
            }
            byte[] archive = SparCodec.compress(TEXT, mode);
            assertArrayEquals(TEXT, SparCodec.decompress(archive), mode.name());
        }
    }

    @Test
    void roundTripsEmptyAndRandomInputs() throws Exception {
        byte[] random = new byte[8192];
        new Random(123456789).nextBytes(random);
        for (byte[] input : Arrays.asList(new byte[0], random)) {
            for (SparCodec.Mode mode : SparCodec.Mode.values()) {
            if (mode == SparCodec.Mode.PI_TOR_WINDOW) {
                continue; // Explicit bounded-window experiment: arbitrary input is intentionally rejected.
            }
                byte[] archive = SparCodec.compress(input, mode);
                assertArrayEquals(input, SparCodec.decompress(archive), mode.name());
            }
        }
    }

    @Test
    void roundTripsTinyInputsInEveryMode() throws Exception {
        for (int size = 1; size <= 8; size++) {
            byte[] input = new byte[size];
            for (int index = 0; index < size; index++) {
                input[index] = (byte) (index * 37 + 11);
            }
            for (SparCodec.Mode mode : SparCodec.Mode.values()) {
            if (mode == SparCodec.Mode.PI_TOR_WINDOW) {
                continue; // Explicit bounded-window experiment: arbitrary input is intentionally rejected.
            }
                byte[] archive = SparCodec.compress(input, mode);
                assertArrayEquals(input, SparCodec.decompress(archive), mode.name() + " size=" + size);
            }
        }
    }

    @Test
    void adaptiveMatchRoundTripsRepeatedDistancesInFixedWidthRecords() throws Exception {
        byte[] input = fixedWidthCsv(1500);
        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        assertArrayEquals(input, SparCodec.decompress(archive));
        assertTrue(archive.length < input.length, "adaptive match must beat the raw container");
    }

    @Test
    void adaptiveMatchRoundTripsOverlappingRuns() throws Exception {
        byte[] zeros = new byte[100_000];
        byte[] pattern = "ab".repeat(30_000).getBytes(StandardCharsets.US_ASCII);
        for (byte[] input : Arrays.asList(zeros, pattern)) {
            byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
            assertArrayEquals(input, SparCodec.decompress(archive));
            assertTrue(archive.length < input.length / 10, "runs must compress strongly");
        }
    }

    @Test
    void adaptiveMatchRoundTripsLongDistances() throws Exception {
        byte[] input = randomBlockTwice(70_000, 987654321L);
        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        assertArrayEquals(input, SparCodec.decompress(archive));
        assertTrue(archive.length < input.length * 3 / 4, "second copy must be found as long matches");
    }

    @Test
    void recordsCodecIdsAndKeepsOldMatchArchivesReadable() throws Exception {
        byte[] oldMatch = SparCodec.compress(TEXT, SparCodec.Mode.SPHERE_MATCH);
        ArchiveInfo oldInfo = SparCodec.inspect(oldMatch);
        assertEquals(Codec.SPHERE_MATCH, oldInfo.codec());
        assertEquals(4, oldInfo.codec().id());
        assertArrayEquals(TEXT, SparCodec.decompress(oldMatch));

        byte[] adaptive = SparCodec.compress(TEXT, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        ArchiveInfo adaptiveInfo = SparCodec.inspect(adaptive);
        assertEquals(Codec.SPHERE_MATCH_ADAPTIVE, adaptiveInfo.codec());
        assertEquals(5, adaptiveInfo.codec().id());
        assertArrayEquals(TEXT, SparCodec.decompress(adaptive));
    }

    @Test
    void writesValidatedHeaderAndChecksum() throws Exception {
        byte[] archive = SparCodec.compress(TEXT);
        ArchiveInfo info = SparCodec.inspect(archive);
        assertEquals(TEXT.length, info.originalSize());
        assertEquals(archive.length - SparCodec.HEADER_SIZE, info.storedSize());
        assertEquals((byte) 'S', archive[0]);
        assertEquals((byte) 'P', archive[1]);
        assertEquals((byte) 'A', archive[2]);
        assertEquals((byte) 'R', archive[3]);
    }

    @Test
    void autoModeIsNeverLargerThanRawContainer() {
        byte[] archive = SparCodec.compress(TEXT);
        assertTrue(archive.length <= TEXT.length + SparCodec.HEADER_SIZE);
    }

    @Test
    void autoModeIsNeverLargerThanAdaptiveMatch() {
        byte[] input = fixedWidthCsv(600);
        byte[] auto = SparCodec.compress(input, SparCodec.Mode.AUTO);
        byte[] adaptive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        assertTrue(auto.length <= adaptive.length, "AUTO must consider the adaptive match candidate");
    }

    @Test
    void rejectsChecksumCorruption() {
        byte[] archive = SparCodec.compress(TEXT);
        archive[24] ^= 1;
        assertThrows(IOException.class, () -> SparCodec.decompress(archive));
    }

    @Test
    void rejectsArithmeticPayloadCorruption() {
        for (SparCodec.Mode mode : Arrays.asList(
                SparCodec.Mode.SPHERE_CONTEXT,
                SparCodec.Mode.SPHERE_MATCH,
                SparCodec.Mode.SPHERE_MATCH_ADAPTIVE,
                SparCodec.Mode.SPHERE_FORMULA)) {
            byte[] archive = SparCodec.compress(TEXT, mode);
            archive[SparCodec.HEADER_SIZE] ^= 0x40;
            assertThrows(IOException.class, () -> SparCodec.decompress(archive), mode.name());
        }
    }

    @Test
    void rejectsUnknownCodecIdAndNonZeroFlags() {
        byte[] unknownCodec = SparCodec.compress(TEXT, SparCodec.Mode.DEFLATE);
        unknownCodec[5] = (byte) 99;
        assertThrows(IOException.class, () -> SparCodec.decompress(unknownCodec));

        byte[] unknownFlags = SparCodec.compress(TEXT, SparCodec.Mode.DEFLATE);
        unknownFlags[6] = 1;
        assertThrows(IOException.class, () -> SparCodec.decompress(unknownFlags));
    }

    @Test
    void rejectsTruncatedArchive() {
        byte[] archive = SparCodec.compress(TEXT);
        byte[] truncated = Arrays.copyOf(archive, archive.length - 1);
        assertThrows(IOException.class, () -> SparCodec.decompress(truncated));
    }

    @Test
    void rejectsTruncatedAdaptivePayload() {
        byte[] archive = SparCodec.compress(TEXT, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        byte[] truncated = Arrays.copyOf(archive, archive.length - 1);
        assertThrows(IOException.class, () -> SparCodec.decompress(truncated));
    }
}