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
}
