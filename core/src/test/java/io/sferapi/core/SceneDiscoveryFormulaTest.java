package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneDiscoveryFormulaTest {
    @Test
    void discoversBackgroundPeriodsAndShapesWithoutGeneratorParameters() throws Exception {
        byte[] input = Files.readAllBytes(corpus().resolve("images/scene.bmp"));
        SceneDiscoveryFormula.Candidate candidate = SceneDiscoveryFormula.fit(input, 0, input.length);

        assertNotNull(candidate);
        int[] parameters = candidate.parameters();
        assertEquals(2, parameters[3], "red background is a vertical harmonic");
        assertEquals(35, parameters[4]);
        assertEquals(1, parameters[5], "green background is a horizontal harmonic");
        assertEquals(45, parameters[6]);
        assertEquals(3, parameters[7], "blue background is diagonal");
        assertEquals(70, parameters[8]);
        assertTrue(parameters[2] >= 2, "rectangle and ellipse geometry should be discovered");
        assertArrayEquals(candidate.generated(),
                SceneDiscoveryFormula.restore(candidate.serialized(), input.length).generated());

        byte[] payload = SphereFormulaCodec.compress(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
    }

    @Test
    void discoveryIsDeterministicAndLeavesGeneratorAssistedWinnerIntact() throws Exception {
        byte[] input = Files.readAllBytes(corpus().resolve("images/scene.bmp"));
        SceneDiscoveryFormula.Candidate first = SceneDiscoveryFormula.fit(input, 0, input.length);
        SceneDiscoveryFormula.Candidate second = SceneDiscoveryFormula.fit(input, 0, input.length);
        assertNotNull(first);
        assertArrayEquals(first.serialized(), second.serialized());
        assertArrayEquals(first.generated(), second.generated());

        FormulaAnalysis analysis = SparCodec.analyzeFormulaOracle(input, 0);
        assertEquals(12, analysis.blocks().getFirst().familyId());
        assertEquals(3180, analysis.archiveBytes());
    }

    @Test
    void realPhotographRoundTripDoesNotRegressExistingWinner() throws Exception {
        byte[] input = Files.readAllBytes(realImages().resolve("camera.bmp"));
        SceneDiscoveryFormula.Candidate candidate = SceneDiscoveryFormula.fit(input, 0, input.length);
        assertNotNull(candidate);
        assertArrayEquals(candidate.generated(),
                SceneDiscoveryFormula.restore(candidate.serialized(), input.length).generated());

        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(analysis.archiveBytes() <= 152_610,
                "real-camera archive regressed to " + analysis.archiveBytes());
    }

    private static Path corpus() {
        Path path = Path.of("benchmark-data");
        return Files.isDirectory(path) ? path : Path.of("..", "benchmark-data");
    }

    private static Path realImages() {
        Path path = Path.of("real-image-data");
        return Files.isDirectory(path) ? path : Path.of("..", "real-image-data");
    }
}
