package io.sferapi.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiHelixFormulaTest {
    @Test
    void entirePrefixMatchesIndependentHighPrecisionComputation() throws Exception {
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(PiHelixFormula.prefixDigitsForTest().getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        assertEquals("1d2d3dcaaade76994e5e8cf00f69110705b08809d77ef1363e6743b574bd09c9",
                java.util.HexFormat.of().formatHex(digest));
        String prefix = PiHelixFormula.prefixDigitsForTest();
        for (int index = 0; index <= PiHelixFormula.PREFIX_DIGITS - 4; index++) {
            assertEquals(prefix.substring(index, index + 4), PiHex.hexDigits(index, 4),
                    "four-digit BBP slice at " + index);
        }
    }

    @Test
    void independentGlobalAndLocalStepsProduceTinyExactArchive() throws Exception {
        byte[] input = independentPath(256);
        PiHelixFormula.Candidate candidate = PiHelixFormula.fit(input, 0, input.length);

        assertNotNull(candidate);
        assertEquals(1, candidate.parameters()[3], "independent helix path");
        assertArrayEquals(input, candidate.generated());
        assertArrayEquals(input, PiHelixFormula.restore(candidate.serialized(), input.length).generated());

        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertEquals("pi-helix", analysis.blocks().getFirst().family());
        assertTrue(analysis.archiveBytes() <= 44, "archive regressed to " + analysis.archiveBytes() + " bytes");
    }

    @Test
    void linearIndexPathRoundTrips() throws Exception {
        byte[] input = linearPath(64, 17, 53);
        PiHelixFormula.Candidate candidate = PiHelixFormula.fit(input, 0, input.length);

        assertNotNull(candidate);
        assertEquals(0, candidate.parameters()[3], "linear index path");
        assertArrayEquals(input, candidate.generated());
        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(analysis.archiveBytes() <= 42, "linear archive regressed to " + analysis.archiveBytes());
    }

    @Test
    void beamSearchRecoversWhenTheFirstThreeTokensAreAbsent() throws Exception {
        byte[] input = independentPath(256);
        int absent = absentToken();
        for (int token = 0; token < 3; token++) {
            input[token * 2] = (byte) (absent >>> 8);
            input[token * 2 + 1] = (byte) absent;
        }

        PiHelixFormula.Candidate candidate = PiHelixFormula.fit(input, 0, input.length);
        assertNotNull(candidate);
        assertEquals(1, candidate.parameters()[3]);
        assertTrue(candidate.parameters()[9] >= 3, "the absent prefix tokens must use fallback");
        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertEquals("pi-helix", analysis.blocks().getFirst().family());
        assertTrue(analysis.archiveBytes() < 80,
                "damaged-anchor archive was " + analysis.archiveBytes() + " bytes");
    }

    @Test
    void nearestOccurrenceCorrectionPreservesExactBytes() throws Exception {
        byte[] input = independentPath(256);
        int token = 10;
        long originalIndex = independentIndex(token);
        int corrected = tokenAt((int) originalIndex + 7);
        input[token * 2] = (byte) (corrected >>> 8);
        input[token * 2 + 1] = (byte) corrected;

        PiHelixFormula.Candidate candidate = PiHelixFormula.fit(input, 0, input.length);
        assertNotNull(candidate);
        assertArrayEquals(input, candidate.generated());
        assertArrayEquals(input, PiHelixFormula.restore(candidate.serialized(), input.length).generated());
        byte[] payload = SphereFormulaCodec.compress(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
    }

    @Test
    void occurrenceBranchingBeatsNearestChoiceOnRepeatedAlternativeCorrections() throws Exception {
        byte[] input = independentPath(256);
        for (int token = 20; token < 120; token++) {
            int value = tokenAt(independentIndex(token) + 512);
            input[token * 2] = (byte) (value >>> 8);
            input[token * 2 + 1] = (byte) value;
        }

        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertEquals("pi-helix", analysis.blocks().getFirst().family());
        assertTrue(analysis.archiveBytes() <= 125,
                "occurrence-branching archive was " + analysis.archiveBytes() + " bytes");
    }

    @Test
    void variableLengthBlocksRecoverEvenAndOddFiles() throws Exception {
        for (boolean odd : new boolean[] {false, true}) {
            byte[] input = variablePath(odd);
            PiHelixFormula.Candidate candidate = PiHelixFormula.fitVariable(input, 0, input.length);
            assertNotNull(candidate);
            assertArrayEquals(input, candidate.generated());
            assertArrayEquals(input, PiHelixFormula.restoreVariable(candidate.serialized(), input.length).generated());

            byte[] payload = SphereFormulaCodec.compress(input, 0);
            FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
            assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
            assertEquals("pi-helix-var", analysis.blocks().getFirst().family());
            assertEquals(0, analysis.residualBytes());
            assertTrue(analysis.archiveBytes() <= 48,
                    "variable archive was " + analysis.archiveBytes() + " bytes");
        }
    }

    @Test
    void pathLeavingPrefixUsesFallbackInsteadOfOversizedCorrection() throws Exception {
        byte[] input = new byte[512];
        for (int token = 0; token < 256; token++) {
            long index = 17 + token * 53L;
            int value = tokenAt(index <= PiHelixFormula.PREFIX_DIGITS - 4 ? index : 0);
            input[token * 2] = (byte) (value >>> 8);
            input[token * 2 + 1] = (byte) value;
        }
        PiHelixFormula.Candidate candidate = PiHelixFormula.fit(input, 0, input.length);
        assertNotNull(candidate);
        byte[] payload = SphereFormulaCodec.compress(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
    }

    @Test
    void ordinaryTextAndBmpRemainLosslessWithFallback() throws Exception {
        byte[] text = "A finite pi prefix cannot contain every natural-language token; fallback remains exact."
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if ((text.length & 1) != 0) {
            text = java.util.Arrays.copyOf(text, text.length + 1);
        }
        byte[] payload = SphereFormulaCodec.compress(text, 0);
        assertArrayEquals(text, SphereFormulaCodec.decompress(payload, 0, text.length));

        byte[] bmp = java.nio.file.Files.readAllBytes(bmpPath());
        byte[] excerpt = java.util.Arrays.copyOf(bmp, 4096);
        payload = SphereFormulaCodec.compress(excerpt, 0);
        assertArrayEquals(excerpt, SphereFormulaCodec.decompress(payload, 0, excerpt.length));
    }

    private static byte[] independentPath(int tokens) {
        byte[] result = new byte[tokens * 2];
        for (int token = 0; token < tokens; token++) {
            int value = tokenAt(independentIndex(token));
            result[token * 2] = (byte) (value >>> 8);
            result[token * 2 + 1] = (byte) value;
        }
        return result;
    }

    private static long independentIndex(int token) {
        int position = (3 + token) % 4;
        int local = (2 + token) % 4;
        int global = token;
        return (global * 4L + local) * 4 + position;
    }

    private static byte[] linearPath(int tokens, int initial, int step) {
        byte[] result = new byte[tokens * 2];
        for (int token = 0; token < tokens; token++) {
            int value = tokenAt(initial + token * step);
            result[token * 2] = (byte) (value >>> 8);
            result[token * 2 + 1] = (byte) value;
        }
        return result;
    }

    private static byte[] variablePath(boolean odd) {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        int blocks = odd ? 61 : 60;
        for (int token = 0; token < blocks; token++) {
            int byteLength;
            if (odd && token == blocks - 1) {
                byteLength = 1;
            } else {
                byteLength = token < 8 || (token - 8) % 3 != 0 ? 2 : 1;
            }
            int value = tokenAt(17 + token * 13L, byteLength);
            if (byteLength == 2) {
                output.write(value >>> 8);
            }
            output.write(value);
        }
        return output.toByteArray();
    }

    private static int absentToken() {
        String prefix = PiHelixFormula.prefixDigitsForTest();
        for (int token = 0; token <= 0xFFFF; token++) {
            if (!prefix.contains(String.format("%04X", token))) {
                return token;
            }
        }
        throw new AssertionError("The short prefix unexpectedly contains every token");
    }

    private static int tokenAt(long index) {
        return tokenAt(index, 2);
    }

    private static int tokenAt(long index, int byteLength) {
        return Integer.parseInt(PiHex.hexDigits(Math.toIntExact(index), byteLength * 2), 16);
    }

    private static java.nio.file.Path bmpPath() {
        java.nio.file.Path path = java.nio.file.Path.of("benchmark-data", "images", "scene.bmp");
        return java.nio.file.Files.exists(path) ? path
                : java.nio.file.Path.of("..", "benchmark-data", "images", "scene.bmp");
    }
}
