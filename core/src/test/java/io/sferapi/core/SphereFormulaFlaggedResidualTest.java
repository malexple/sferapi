package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaFlaggedResidualTest {
    @Test
    void periodicDataWithSparseNoiseRoundTripsAndStaysSmall() throws Exception {
        Random random = new Random(7);
        byte[] template = new byte[61];
        random.nextBytes(template);
        byte[] input = new byte[262_144];
        for (int index = 0; index < input.length; index++) {
            input[index] = template[index % template.length];
            if (random.nextInt(100) == 0) {
                input[index] = (byte) random.nextInt(256);
            }
        }

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(first, second, "encoding must be deterministic");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertTrue(first.length < input.length / 20, "payload was " + first.length + " bytes");
    }

    @Test
    void linearDataWithSmallNoiseRoundTrips() throws Exception {
        Random random = new Random(11);
        byte[] input = new byte[70_000];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (Math.round(127 + 100 * Math.sin(index / 60.0)) + random.nextInt(3) - 1);
        }

        byte[] payload = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
    }
}
