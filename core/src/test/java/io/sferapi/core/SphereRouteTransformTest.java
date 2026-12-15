package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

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

    @Test
    void metricsDescribeTheExactEncodedRoute() {
        byte[] input = new byte[4096];
        new Random(43).nextBytes(input);

        SphereRouteTransform.RouteMetrics metrics = SphereRouteTransform.measure(input, 2);
        byte[] route = SphereRouteTransform.encode(input, 2);

        assertEquals(input.length, metrics.inputBytes());
        assertEquals(route.length, metrics.routeBytes());
        assertEquals(DeflateCodec.compress(route).length, metrics.routeDeflateBytes());
        assertEquals(input.length, Arrays.stream(metrics.rankHistogram()).sum());
        // A finite random sample has slightly less marginal entropy than its uniform source.
        assertEquals(8.0, metrics.sourceEntropyBitsPerByte(), 0.06);
        assertEquals(255, metrics.percentile(1.0));
        assertEquals(100.0, metrics.ranksAtMostPercent(255), 0.000001);
    }

    @Test
    void repeatedByteHasZeroRankAndZeroEntropy() {
        byte[] input = new byte[128];

        SphereRouteTransform.RouteMetrics metrics = SphereRouteTransform.measure(input, 0);

        assertEquals(0.0, metrics.meanRank());
        assertEquals(0, metrics.maximumRank());
        assertEquals(0, metrics.percentile(0.95));
        assertEquals(input.length, metrics.ranksAtMost(0));
        assertEquals(0.0, metrics.sourceEntropyBitsPerByte());
        assertEquals(0.0, metrics.rankEntropyBitsPerByte());
        assertEquals(0.0, metrics.sourceConditionalEntropyBitsPerByte());
        assertEquals(0.0, metrics.rankConditionalEntropyBitsPerByte());
        assertEquals(input.length, metrics.routeBytes());
    }

    @Test
    void emptyInputHasDefinedMetrics() {
        SphereRouteTransform.RouteMetrics metrics = SphereRouteTransform.measure(new byte[0], 0);

        assertEquals(0, metrics.inputBytes());
        assertEquals(0, metrics.routeBytes());
        assertEquals(0.0, metrics.meanRank());
        assertEquals(0, metrics.percentile(0.99));
        assertEquals(0.0, metrics.leb128BitsPerByte());
        assertEquals(DeflateCodec.compress(new byte[0]).length, metrics.routeDeflateBytes());
    }
}
