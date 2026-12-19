package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneRegionFormulaTest {
    @Test
    void regionalModelsRestoreEveryRealPhotograph() throws Exception {
        for (String name : new String[] {"astronaut", "coffee", "camera"}) {
            byte[] input = Files.readAllBytes(realImages().resolve(name + ".bmp"));
            SceneRegionFormula.Candidate candidate = SceneRegionFormula.fit(input, 0, input.length);
            assertNotNull(candidate, name);
            assertTrue(candidate.parameters()[2] > 1, name + " should be segmented");
            assertTrue(candidate.serialized().length < 20_000,
                    name + " model was " + candidate.serialized().length + " bytes");
            assertArrayEquals(candidate.generated(),
                    SceneRegionFormula.restore(candidate.serialized(), input.length).generated(), name);
        }
    }

    @Test
    void realCameraRoundTripDoesNotRegress() throws Exception {
        byte[] input = Files.readAllBytes(realImages().resolve("camera.bmp"));
        SceneRegionFormula.Candidate first = SceneRegionFormula.fit(input, 0, input.length);
        SceneRegionFormula.Candidate second = SceneRegionFormula.fit(input, 0, input.length);
        assertNotNull(first);
        assertArrayEquals(first.serialized(), second.serialized());
        assertArrayEquals(first.generated(), second.generated());

        byte[] payload = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length));
        assertTrue(analysis.archiveBytes() <= 152_610,
                "regional camera archive regressed to " + analysis.archiveBytes());
    }

    private static Path realImages() {
        Path path = Path.of("real-image-data");
        return Files.isDirectory(path) ? path : Path.of("..", "real-image-data");
    }
}
