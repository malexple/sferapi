package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaAr2NoisyTest {
    @Test
    void stationaryNoisyAr2ProcessUsesAWideIntercept() throws Exception {
        Random random = new Random(20261218);
        byte[] input = new byte[262_144];
        int previous = 128;
        int previous2 = 128;
        for (int index = 0; index < input.length; index++) {
            double value = 128 + 1.6 * (previous - 128) - 0.8 * (previous2 - 128);
            int next = (int) Math.round(value) + random.nextInt(7) - 3;
            next = Math.max(0, Math.min(255, next));
            input[index] = (byte) next;
            previous2 = previous;
            previous = next;
        }

        int[] fit = Ar2Fit.fit(input, 0, 65_536);
        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertTrue(Math.abs(fit[2]) > 32_767, "intercept was clamped: " + fit[2]);
        assertArrayEquals(first, second, "encoding must be deterministic");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertTrue(first.length < 94_500, "payload was " + first.length + " bytes");
    }
}
