package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereContextCodecTest {
    @Test
    void roundTripsEveryMapOnStructuredAndRandomData() throws Exception {
        byte[] sequential = new byte[2048];
        for (int index = 0; index < sequential.length; index++) {
            sequential[index] = (byte) index;
        }
        byte[] random = new byte[4096];
        new Random(20261215).nextBytes(random);
        byte[] text = ("context coding of sphere ranks; контекстное кодирование; ")
                .repeat(80).getBytes(StandardCharsets.UTF_8);

        for (byte[] input : Arrays.asList(new byte[0], new byte[]{42}, sequential, random, text)) {
            for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
                byte[] encoded = SphereContextCodec.compress(input, mapId);
                assertArrayEquals(input, SphereContextCodec.decompress(encoded, mapId, input.length),
                        "map=" + mapId + ", size=" + input.length);
            }
        }
    }

    @Test
    void roundTripsAcrossFrequencyRescaling() throws Exception {
        byte[] input = new byte[100_000];
        Random random = new Random(77);
        for (int index = 0; index < input.length; index++) {
            input[index] = switch (random.nextInt(10)) {
                case 0, 1, 2, 3, 4, 5, 6, 7 -> 0;
                case 8 -> 1;
                default -> (byte) random.nextInt(256);
            };
        }

        byte[] encoded = SphereContextCodec.compress(input, 3);
        assertArrayEquals(input, SphereContextCodec.decompress(encoded, 3, input.length));
    }

    @Test
    void encodingIsDeterministicAndForcedModeKeepsCodecId() throws Exception {
        byte[] input = "abababababababababababab".getBytes(StandardCharsets.UTF_8);

        assertArrayEquals(SphereContextCodec.compress(input, 2), SphereContextCodec.compress(input, 2));
        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_CONTEXT);
        assertEquals(Codec.SPHERE_CONTEXT, SparCodec.inspect(archive).codec());
    }

    @Test
    void matchModeRoundTripsRepetitiveOverlappingAndRandomData() throws Exception {
        byte[] repetitive = "abcdefghabcdefgh".repeat(1000).getBytes(StandardCharsets.UTF_8);
        byte[] zeros = new byte[16_384];
        byte[] distant = new byte[8192];
        new Random(91).nextBytes(distant);
        byte[] phrase = "long-distance-match-phrase-".getBytes(StandardCharsets.UTF_8);
        System.arraycopy(phrase, 0, distant, 37, phrase.length);
        System.arraycopy(phrase, 0, distant, 7900, phrase.length);
        byte[] random = new byte[4096];
        new Random(92).nextBytes(random);

        for (byte[] input : Arrays.asList(new byte[0], new byte[]{7}, repetitive, zeros, distant, random)) {
            for (int mapId = 0; mapId < SphereRouteTransform.MAP_COUNT; mapId++) {
                byte[] encoded = SphereContextCodec.compressMatches(input, mapId);
                assertArrayEquals(input, SphereContextCodec.decompressMatches(encoded, mapId, input.length),
                        "match map=" + mapId + ", size=" + input.length);
                byte[] window = SphereContextCodec.compressMatchesWindow(input, mapId);
                assertArrayEquals(input, SphereContextCodec.decompressMatches(window, mapId, input.length),
                        "window map=" + mapId + ", size=" + input.length);
            }
        }
    }

    @Test
    void matchModeUsesMatchesAndKeepsForcedCodecId() throws Exception {
        byte[] input = "abcdefgh".repeat(2000).getBytes(StandardCharsets.UTF_8);
        byte[] context = SphereContextCodec.compress(input, 0);
        byte[] matched = SphereContextCodec.compressMatches(input, 0);

        assertArrayEquals(matched, SphereContextCodec.compressMatches(input, 0));
        assertTrue(matched.length < context.length);
        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH);
        assertEquals(Codec.SPHERE_MATCH, SparCodec.inspect(archive).codec());
        assertArrayEquals(input, SparCodec.decompress(archive));
    }

    @Test
    void adaptiveMatchRoundTripsShortRepeatMatches() throws Exception {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < 4000; index++) {
            builder.append("id=").append(index).append(";v=").append(index * 7 % 1000).append(";ok\n");
        }
        byte[] input = builder.toString().getBytes(StandardCharsets.US_ASCII);
        byte[] archive = SparCodec.compress(input, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE);
        assertArrayEquals(input, SparCodec.decompress(archive));
    }
}
