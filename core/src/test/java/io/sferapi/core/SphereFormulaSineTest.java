package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaSineTest {
    @Test
    void sineWithUnitNoiseApproachesTheEntropyFloor() throws Exception {
        Random random = new Random(100);
        byte[] input = new byte[262_144];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (Math.round(127 + 100 * Math.sin(index / 80.0)) + random.nextInt(3) - 1);
        }

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(first, second, "encoding must be deterministic");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertTrue(first.length < 62_000, "payload was " + first.length + " bytes");
    }

    @Test
    void shiftedSineWithWiderNoiseStillBeatsDeltaCoding() throws Exception {
        Random random = new Random(7);
        byte[] input = new byte[100_000];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (Math.round(128 + 90 * Math.sin(0.0071 * index + 1.3))
                    + random.nextInt(5) - 2);
        }

        byte[] payload = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(payload.length < 35_000, "payload was " + payload.length + " bytes");
    }
}
