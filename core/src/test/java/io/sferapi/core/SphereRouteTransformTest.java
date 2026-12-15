package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SphereRouteTransformTest {
    @Test
    void roundTripsEveryByteValueOnEveryMap() throws Exception {
        byte[] input = new byte[2048];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (index % 256);
        }

        for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
            byte[] route = SphereRouteTransform.encode(input, mapId);
            assertArrayEquals(input, SphereRouteTransform.decode(route, mapId, input.length));
        }
    }

    @Test
    void roundTripsRandomData() throws Exception {
        byte[] input = new byte[4096];
        new Random(42).nextBytes(input);
        byte[] route = SphereRouteTransform.encode(input, 0);
        assertArrayEquals(input, SphereRouteTransform.decode(route, 0, input.length));
    }
}
