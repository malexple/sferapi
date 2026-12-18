package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormulaAnalysisTest {
    @Test
    void exactLcgAnalysisDescribesActualPayloadAndCandidates() throws Exception {
        byte[] input = new byte[8192];
        int state = 0x4D53;
        for (int position = 0; position < input.length; position += 2) {
            input[position] = (byte) (state >>> 8);
            input[position + 1] = (byte) state;
            state = (20_077 * state + 12_345) & 0xFFFF;
        }

        byte[] before = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        byte[] after = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(before, after, "analysis must not alter encoder state or output");
        assertEquals(before.length, analysis.payloadBytes());
        assertEquals(1, analysis.blocks().size());
        FormulaAnalysis.BlockAnalysis block = analysis.blocks().getFirst();
        assertEquals(3, block.familyId());
        assertEquals(100.0, block.exactPredictionPercent());
        assertEquals(100.0, block.zeroCorrectionPercent());
        assertEquals(1, block.candidates().stream().filter(FormulaAnalysis.CandidateAnalysis::selected).count());
        assertTrue(block.candidates().size() > 1);
        assertEquals(block.totalBytes() + 1, analysis.payloadBytes());
    }

    @Test
    void orbitAnalysisSeparatesGeometricHitsFromZeroRanks() throws Exception {
        int[] quaternion = {28_756, 1775, 5827, 14_480};
        SphereFixedGeometry.Geometry geometry = SphereFixedGeometry.geometry(0);
        Random random = new Random(95);
        byte[] input = new byte[16_384];
        int current = 17;
        input[0] = 17;
        for (int position = 1; position < input.length; position++) {
            current = random.nextDouble() < 0.03
                    ? random.nextInt(256)
                    : SphereFixedGeometry.nearest(quaternion, current, geometry.coordinates());
            input[position] = (byte) current;
        }

        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        FormulaAnalysis.BlockAnalysis block = analysis.blocks().getFirst();

        assertTrue(block.familyId() >= 1 && block.familyId() <= 7);
        assertEquals(input.length - 1, block.observations());
        assertEquals(block.observations(), Arrays.stream(block.rankHistogram()).sum());
        assertEquals(input.length, block.predictionOutcomes().length);
        assertTrue(block.exactPredictionPercent() > 80.0);
        assertTrue(block.meanRank() >= 0.0);
        assertTrue(block.candidates().stream().anyMatch(candidate -> candidate.familyId() == 7));
    }

    @Test
    void emptyInputHasAnEmptyAtlas() throws Exception {
        FormulaAnalysis analysis = SparCodec.analyzeFormula(new byte[0], 0);

        assertEquals(0, analysis.inputSize());
        assertEquals(1, analysis.payloadBytes());
        assertEquals(SparCodec.HEADER_SIZE + 1, analysis.archiveBytes());
        assertTrue(analysis.blocks().isEmpty());
    }
}
