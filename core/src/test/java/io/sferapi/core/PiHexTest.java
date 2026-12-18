package io.sferapi.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PiHexTest {
    @Test
    void matchesKnownPiHexPrefix() {
        assertEquals("243F6A8885", PiHex.hexDigits(0, 10));
    }

    @Test
    void supportsRandomAccessSlices() {
        assertEquals("85A3", PiHex.hexDigits(8, 4));
    }

    @Test
    void staysAccurateAcrossTheExperimentalHelixPrefix() {
        // This double-precision BBP implementation is intentionally used only for short slices.
        assertEquals("49F1", PiHex.hexDigits(1000, 4));
        assertEquals("8326", PiHex.hexDigits(2000, 4));
        assertEquals("D65F", PiHex.hexDigits(4000, 4));
        assertEquals("A969", PiHex.hexDigits(4080, 4));
    }
}
