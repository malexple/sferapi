package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigInteger;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiTorWindowCodecTest {
    @Test
    void representsSpiralAndTorusScalesSymbolically() {
        BigInteger c = BigInteger.ONE.shiftLeft(62);
        assertEquals(c, TorScale.spiralCapacity().toBigInteger());
        assertEquals(c.multiply(BigInteger.valueOf(62)), TorScale.t1BinaryExponent().toBigInteger());
        assertEquals(c.multiply(BigInteger.valueOf(62)).add(BigInteger.ONE),
                TorScale.t1CapacityBitLength().toBigInteger());
        assertEquals("(2^62)^(2^62)", TorScale.T1_CAPACITY_EXPRESSION);
    }

    @Test
    void representsT1PowerOfFiftyPlusMinusTenExactly() {
        TorScale.PowerWindow window = TorScale.powerWindow(50, 10);
        BigInteger anchor = BigInteger.ONE.shiftLeft(50);
        assertEquals(anchor, window.anchor().toBigInteger());
        assertEquals(anchor.subtract(BigInteger.TEN), window.lower().toBigInteger());
        assertEquals(anchor.add(BigInteger.TEN), window.upper().toBigInteger());
        assertEquals(21, window.candidateCount());
    }

    @Test
    void roundTripsEveryIndexInASmallWindowThroughRealBbpSearch() throws Exception {
        PiTorWindowOptions options = new PiTorWindowOptions(4, 3);
        for (int index = 13; index <= 19; index++) {
            byte[] input = {(byte) index};
            byte[] archive = SparCodec.compressPiTorWindow(input, options);
            assertEquals(Codec.PI_TOR_WINDOW, SparCodec.inspect(archive).codec());
            assertArrayEquals(input, SparCodec.decompress(archive), "index=" + index);
        }
    }

    @Test
    void restoresLeadingZerosAndOriginalLengthWithoutRawFallback() throws Exception {
        byte[] input = new byte[PiTorWindowOptions.MAX_INPUT_BYTES];
        input[input.length - 1] = 20;
        PiTorWindowOptions options = new PiTorWindowOptions(4, 10);
        byte[] archive = SparCodec.compressPiTorWindow(input, options);
        assertTrue(archive.length < 64, "full archive=" + archive.length);
        PiTorWindowAnalysis analysis = SparCodec.analyzePiTorWindow(archive);
        assertEquals(21, analysis.candidateCount());
        assertEquals("2^4", analysis.anchor());
        assertEquals(input.length, analysis.originalBytes());
        assertArrayEquals(input, SparCodec.decompress(archive));
    }

    @Test
    void restoresZeroAtTheLowerWindowBoundary() throws Exception {
        byte[] input = {0};
        byte[] archive = SparCodec.compressPiTorWindow(input, new PiTorWindowOptions(1, 2));
        assertArrayEquals(input, SparCodec.decompress(archive));
    }

    @Test
    void rejectsOutsideWindowInsteadOfWritingRaw() {
        assertThrows(IllegalArgumentException.class, () -> SparCodec.compressPiTorWindow(
                new byte[]{100}, new PiTorWindowOptions(4, 10)));
    }

    @Test
    void hugeCoordinateDoesNotPretendThatHugeBbpWasComputed() {
        byte[] input = BigInteger.ONE.shiftLeft(50).toByteArray();
        assertThrows(IllegalArgumentException.class,
                () -> SparCodec.compressPiTorWindow(input, PiTorWindowOptions.defaults()));
    }

    @Test
    void isDeterministicAndRejectsSignatureCorruption() throws Exception {
        byte[] input = {20};
        PiTorWindowOptions options = new PiTorWindowOptions(4, 10);
        byte[] archive = SparCodec.compressPiTorWindow(input, options);
        assertArrayEquals(archive, SparCodec.compressPiTorWindow(input, options));
        byte[] corrupt = archive.clone();
        corrupt[SparCodec.HEADER_SIZE + 7] ^= 1;
        assertThrows(IOException.class, () -> SparCodec.decompress(corrupt));
    }

    @Test
    void autoAndPreviousCodecsDoNotChange() throws Exception {
        byte[] input = new byte[8192];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (index * 31 + 17);
        }
        assertNotEquals(Codec.PI_TOR_WINDOW, SparCodec.inspect(SparCodec.compress(input)).codec());
        for (Codec codec : Arrays.asList(Codec.RAW, Codec.DEFLATE, Codec.SPHERE,
                Codec.SPHERE_CONTEXT, Codec.SPHERE_MATCH, Codec.SPHERE_MATCH_ADAPTIVE,
                Codec.SPHERE_FORMULA, Codec.PI_RECURSIVE, Codec.LONG_COORDINATE)) {
            byte[] archive = SparCodec.compress(input, SparCodec.Mode.valueOf(codec.name()));
            assertArrayEquals(input, SparCodec.decompress(archive), codec.cliName());
        }
    }
}
