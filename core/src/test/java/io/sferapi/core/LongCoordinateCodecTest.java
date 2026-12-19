package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LongCoordinateCodecTest {
    @Test
    void oneMiBRandomAlwaysUsesCoordinatesWithoutRawFallback() throws Exception {
        byte[] input = new byte[LongCoordinateCodec.MAX_INPUT_BYTES];
        new Random(20261220).nextBytes(input);
        byte[] archive = SparCodec.compressLongCoordinate(input);

        assertArrayEquals(input, SparCodec.decompress(archive));
        assertEquals(Codec.LONG_COORDINATE, SparCodec.inspect(archive).codec());
        assertTrue(archive.length <= input.length + 100,
                "packed coordinate overhead was " + (archive.length - input.length));
        LongCoordinateAnalysis analysis = SparCodec.analyzeLongCoordinate(archive);
        assertEquals(2, analysis.method());
        assertEquals(LongCoordinateCodec.COORDINATE_BITS, analysis.sectorsPerSpiralBits());
        assertEquals((analysis.numericBits() + 61) / 62, analysis.coordinateCount());
    }

    @Test
    void zeroAndLeadingZeroValuesPreserveTheirOriginalLength() throws Exception {
        byte[] zeros = new byte[LongCoordinateCodec.MAX_INPUT_BYTES];
        byte[] zeroArchive = SparCodec.compressLongCoordinate(zeros);
        assertArrayEquals(zeros, SparCodec.decompress(zeroArchive));
        assertTrue(zeroArchive.length < 100, "zero archive was " + zeroArchive.length);
        assertEquals(0, SparCodec.analyzeLongCoordinate(zeroArchive).numericBits());
        assertEquals(1, SparCodec.analyzeLongCoordinate(zeroArchive).coordinateCount());

        byte[] leading = new byte[1024];
        leading[1023] = 42;
        byte[] leadingArchive = SparCodec.compressLongCoordinate(leading);
        assertArrayEquals(leading, SparCodec.decompress(leadingArchive));
        assertTrue(leadingArchive.length < 100);
        assertEquals(6, SparCodec.analyzeLongCoordinate(leadingArchive).numericBits());
    }

    @Test
    void roundTripsEmptyTinyBoundaryAndDenseValues() throws Exception {
        for (int length = 0; length <= 128; length++) {
            byte[] input = new byte[length];
            for (int index = 0; index < length; index++) {
                input[index] = (byte) (index * 73 + length * 11);
            }
            byte[] archive = SparCodec.compressLongCoordinate(input);
            assertArrayEquals(input, SparCodec.decompress(archive), "length=" + length);
        }
        for (int length = 1; length <= 32; length++) {
            byte[] input = new byte[length];
            java.util.Arrays.fill(input, (byte) 0xFF);
            assertArrayEquals(input, SparCodec.decompress(SparCodec.compressLongCoordinate(input)),
                    "FF length=" + length);
        }
    }

    @Test
    void packed62AndDeflatePacked62RemainDirectlyDecodable() throws Exception {
        for (int length = 0; length <= 80; length++) {
            byte[] input = new byte[length];
            for (int index = 0; index < length; index++) {
                input[index] = (byte) (index * 29 + length);
            }
            for (boolean deflate : new boolean[] {false, true}) {
                byte[] payload = LongCoordinateCodec.compressPackedForTest(input, deflate);
                assertArrayEquals(input, LongCoordinateCodec.decompress(payload, input.length),
                        "packed length=" + length + ", deflate=" + deflate);
            }
        }
    }

    @Test
    void repeatedCoordinatesCanDeflateAndEncodingIsDeterministic() throws Exception {
        byte[] input = new byte[LongCoordinateCodec.MAX_INPUT_BYTES];
        java.util.Arrays.fill(input, (byte) 0xFF);
        byte[] archive = SparCodec.compressLongCoordinate(input);
        assertArrayEquals(archive, SparCodec.compressLongCoordinate(input));
        assertArrayEquals(input, SparCodec.decompress(archive));
        assertTrue(archive.length < 2000, "FF archive was " + archive.length);
        assertEquals(3, SparCodec.analyzeLongCoordinate(archive).method());
    }

    @Test
    void rejectsCorruptionOversizeAndNeverEntersAuto() throws Exception {
        byte[] input = new byte[256];
        input[255] = 17;
        byte[] archive = SparCodec.compressLongCoordinate(input);
        archive[archive.length - 1] ^= 1;
        assertThrows(java.io.IOException.class, () -> SparCodec.decompress(archive));
        assertThrows(IllegalArgumentException.class,
                () -> SparCodec.compressLongCoordinate(new byte[LongCoordinateCodec.MAX_INPUT_BYTES + 1]));
        assertNotEquals(Codec.LONG_COORDINATE, SparCodec.inspect(SparCodec.compress(input)).codec());
    }
}
