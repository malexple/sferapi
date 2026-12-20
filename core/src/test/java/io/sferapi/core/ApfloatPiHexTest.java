package io.sferapi.core;

import org.apfloat.Apint;
import org.apfloat.ApintMath;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApfloatPiHexTest {
    @Test
    void matchesKnownPiPrefixWithArbitraryPrecisionArithmetic() {
        assertEquals("243F6A8885A308D3", ApfloatPiHex.hexDigits(new Apint(0), 16, 4096));
        assertEquals("85A3", ApfloatPiHex.hexDigits(new Apint(8), 4, 4096));
    }

    @Test
    void agreesWithLegacyDoubleInsideItsVerifiedShortSlices() {
        for (int offset : new int[]{0, 1, 7, 8, 31, 1000, 4000}) {
            assertEquals(PiHex.hexDigits(offset, 4),
                    ApfloatPiHex.hexDigits(new Apint(offset), 4, 4096),
                    "offset=" + offset);
        }
    }

    @Test
    void acceptsHugeModularExponentWithoutMaterializingThePower() {
        BigInteger exponent = BigInteger.ONE.shiftLeft(62);
        Apint actual = ApintMath.modPow(new Apint(16), new Apint(exponent), new Apint(1009));
        assertEquals(BigInteger.valueOf(16).modPow(exponent, BigInteger.valueOf(1009)),
                actual.toBigInteger());
    }

    @Test
    void rejectsOffsetBeyondTheExplicitSeriesWorkBound() {
        assertThrows(IllegalArgumentException.class,
                () -> ApfloatPiHex.hexDigits(new Apint(4097), 6, 4096));
    }
}
