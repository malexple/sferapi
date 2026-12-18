package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaPeriodLagTest {
    @Test
    void noisyPeriodIsReducedToItsTrueLength() throws Exception {
        Random random = new Random(20261215);
        byte[] template = new byte[37];
        for (int index = 0; index < template.length; index++) {
            template[index] = (byte) (index * 7 + 3);
        }
        byte[] input = new byte[262_144];
        for (int index = 0; index < input.length; index++) {
            input[index] = template[index % template.length];
            if (random.nextInt(97) == 0) {
                input[index] ^= 0x40;
            }
        }

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(first, second, "encoding must be deterministic");
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertTrue(first.length < 3_700, "payload was " + first.length + " bytes");
    }

    @Test
    void repeatedFramesUseTheLagFamily() throws Exception {
        Random random = new Random(5);
        int frame = 30_000;
        byte[] input = new byte[frame * 8];
        for (int index = 0; index < frame; index++) {
            input[index] = (byte) random.nextInt(256);
        }
        for (int index = frame; index < input.length; index++) {
            input[index] = random.nextInt(100) == 0 ? (byte) random.nextInt(256) : input[index - frame];
        }

        byte[] payload = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(payload.length < 45_000, "payload was " + payload.length + " bytes");
    }
}
