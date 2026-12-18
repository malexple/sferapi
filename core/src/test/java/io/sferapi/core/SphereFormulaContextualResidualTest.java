package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaContextualResidualTest {
    @Test
    void phaseDependentNoiseRoundTripsAndUsesThePhaseContext() throws Exception {
        Random random = new Random(21);
        byte[] template = new byte[61];
        random.nextBytes(template);
        byte[] input = new byte[262_144];
        for (int index = 0; index < input.length; index++) {
            input[index] = template[index % template.length];
            if (index % template.length < 3 && random.nextBoolean()) {
                input[index] = (byte) random.nextInt(256);
            }
        }

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(first, second, "encoding must be deterministic");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertTrue(first.length < 10_500, "payload was " + first.length + " bytes");
    }

    @Test
    void smoothSignalWithCorrelatedErrorsRoundTrips() throws Exception {
        Random random = new Random(33);
        byte[] input = new byte[140_001];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (Math.round(127 + 110 * Math.sin(index / 70.0)) + random.nextInt(3) - 1);
        }

        byte[] payload = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
    }
}
