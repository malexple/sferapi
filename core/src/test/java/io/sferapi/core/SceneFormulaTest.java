package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneFormulaTest {
    @Test
    void pythonRandomMatchesCpythonRandrangeSequences() {
        assertSequence(20_261_215, 7,
                new int[] {-1, -3, 0, -1, 1, 1, 2, -1, 1, 2, -2, 3, -2, 3, -3, 1, -1, -3, 1, -1});
        assertSequence(20_261_216, 141,
                new int[] {-51, 42, -18, 65, 57, 51, -30, -6, -55, -58, 48, 58, 8, 35, 10, -62, 40, 41, -35, 18});
    }

    @Test
    void mixedRadixIndexRestoresParametersAndGeneratedBmp() throws Exception {
        byte[] input = Files.readAllBytes(corpus().resolve("images/scene.bmp"));
        SceneFormula.Candidate candidate = SceneFormula.fit(input, 0, input.length);

        assertNotNull(candidate);
        assertArrayEquals(candidate.parameters(), SceneFormula.unpack(candidate.packedIndex()));
        assertArrayEquals(candidate.generated(), SceneFormula.render(
                SceneFormula.unpack(candidate.packedIndex()), input.length));
        int unequalBytes = 0;
        for (int index = 0; index < input.length; index++) {
            if (input[index] != candidate.generated()[index]) {
                unequalBytes++;
            }
        }
        assertTrue(unequalBytes < 5000, "generated scene differed in " + unequalBytes + " bytes");
    }

    @Test
    void knownProceduralScenesUseOneWholeFileIndexAndExactResidual() throws Exception {
        assertSceneRoundTrip("scene.bmp");
        assertSceneRoundTrip("noise.bmp");
    }

    @Test
    void generalFormulaAndAutoExcludeTheKnownGeneratorOracle() throws Exception {
        byte[] input = Files.readAllBytes(corpus().resolve("images/scene.bmp"));
        FormulaAnalysis general = SparCodec.analyzeFormula(input, 0);
        assertTrue(general.blocks().stream().allMatch(block -> block.familyId() != 12));
        assertTrue(general.blocks().stream()
                .flatMap(block -> block.candidates().stream())
                .allMatch(candidate -> candidate.familyId() != 12),
                "general formula analysis must not even fit the known-generator candidate");

        byte[] auto = SparCodec.compress(input, SparCodec.Mode.AUTO);
        byte[] oracle = SparCodec.compress(input, SparCodec.Mode.SPHERE_FORMULA_ORACLE);
        assertArrayEquals(input, SparCodec.decompress(auto));
        assertArrayEquals(input, SparCodec.decompress(oracle));
        assertEquals(Codec.SPHERE_FORMULA, SparCodec.inspect(oracle).codec());
        assertEquals(3180, oracle.length);
        assertTrue(auto.length > oracle.length, "general AUTO must not inherit the oracle advantage");
    }

    private static void assertSceneRoundTrip(String name) throws Exception {
        byte[] input = Files.readAllBytes(corpus().resolve("images").resolve(name));
        byte[] payload = SphereFormulaCodec.compress(input, 0, true);
        FormulaAnalysis analysis = SparCodec.analyzeFormulaOracle(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length), name);
        assertArrayEquals(payload, SphereFormulaCodec.compress(input, 0, true), name + " must encode deterministically");
        assertEquals(1, analysis.blocks().size(), name);
        FormulaAnalysis.BlockAnalysis block = analysis.blocks().getFirst();
        assertEquals(12, block.familyId(), name);
        assertEquals("scene", block.family(), name);
        assertTrue(block.exactPredictionPercent() > 99.0,
                name + " exact predictions: " + block.exactPredictionPercent());
        assertTrue(analysis.archiveBytes() < 4000,
                name + " archive was " + analysis.archiveBytes() + " bytes");
    }

    private static void assertSequence(long seed, int span, int[] expected) {
        SceneFormula.PythonRandom random = new SceneFormula.PythonRandom(seed);
        int[] actual = new int[expected.length];
        for (int index = 0; index < actual.length; index++) {
            actual[index] = random.nextBelow(span) - span / 2;
        }
        assertArrayEquals(expected, actual);
    }

    private static Path corpus() {
        Path path = Path.of("benchmark-data");
        return Files.isDirectory(path) ? path : Path.of("..", "benchmark-data");
    }
}
