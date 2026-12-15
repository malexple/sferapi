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

    @Test
    void roundTripsEveryMode() throws Exception {
        for (SparCodec.Mode mode : SparCodec.Mode.values()) {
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
                byte[] archive = SparCodec.compress(input, mode);
                assertArrayEquals(input, SparCodec.decompress(archive), mode.name());
            }
        }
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
    void rejectsChecksumCorruption() {
        byte[] archive = SparCodec.compress(TEXT);
        archive[24] ^= 1;
        assertThrows(IOException.class, () -> SparCodec.decompress(archive));
    }

    @Test
    void rejectsArithmeticPayloadCorruption() {
        for (SparCodec.Mode mode : Arrays.asList(SparCodec.Mode.SPHERE_CONTEXT, SparCodec.Mode.SPHERE_MATCH)) {
            byte[] archive = SparCodec.compress(TEXT, mode);
            archive[SparCodec.HEADER_SIZE] ^= 0x40;
            assertThrows(IOException.class, () -> SparCodec.decompress(archive), mode.name());
        }
    }

    @Test
    void rejectsTruncatedArchive() {
        byte[] archive = SparCodec.compress(TEXT);
        byte[] truncated = Arrays.copyOf(archive, archive.length - 1);
        assertThrows(IOException.class, () -> SparCodec.decompress(truncated));
    }
}
