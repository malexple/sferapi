package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneRegionMixedFormulaTest {
    @Test
    void mixedModelsRestoreRealPhotographsAndUseAlternativeFamilies() throws Exception {
        int alternatives = 0;
        for (String name : new String[] {"astronaut", "coffee", "camera"}) {
            byte[] input = Files.readAllBytes(realImages().resolve(name + ".bmp"));
            SceneRegionFormula.Candidate candidate = SceneRegionFormula.fitMixed(input, 0, input.length);
            assertNotNull(candidate, name);
            alternatives += candidate.parameters()[4] + candidate.parameters()[5];
            assertArrayEquals(candidate.generated(),
                    SceneRegionFormula.restoreMixed(candidate.serialized(), input.length).generated(), name);
        }
        assertTrue(alternatives > 0, "mixed fit never selected harmonic or period channels");
    }

    @Test
    void realCoffeeRoundTripDoesNotRegressRegionalWinner() throws Exception {
        byte[] input = Files.readAllBytes(realImages().resolve("coffee.bmp"));
        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(analysis.archiveBytes() <= 527_093,
                "mixed coffee archive regressed to " + analysis.archiveBytes());
    }

    private static Path realImages() {
        Path path = Path.of("real-image-data");
        return Files.isDirectory(path) ? path : Path.of("..", "real-image-data");
    }
}
