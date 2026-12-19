package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphicImageCorpusTest {
    private static final List<String> FILES = List.of(
            "external/logos/docker.bmp",
            "external/logos/github.bmp",
            "external/logos/python.bmp",
            "external/screenshots/qownnotes.bmp",
            "external/screenshots/marktext.bmp",
            "external/screenshots/zettlr.bmp",
            "synthetic/geometry-flat.bmp",
            "synthetic/geometry-grid.bmp",
            "synthetic/gradient-geometry.bmp",
            "synthetic/ui-dashboard.bmp");

    @Test
    void screenshotsLogosAndGeometryRemainLosslessInGeneralFormula() throws Exception {
        for (String name : FILES) {
            byte[] input = Files.readAllBytes(graphicImages().resolve(name));
            byte[] payload = SphereFormulaCodec.compress(input, 0);
            assertArrayEquals(input, SphereFormulaCodec.decompress(payload, 0, input.length), name);
        }
    }

    @Test
    void generalAutoAndAtlasExcludeKnownGeneratorOnGraphicData() throws Exception {
        byte[] input = Files.readAllBytes(graphicImages().resolve("synthetic/ui-dashboard.bmp"));
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);
        assertTrue(analysis.blocks().stream()
                        .flatMap(block -> block.candidates().stream())
                        .allMatch(candidate -> candidate.familyId() != 12),
                "graphic corpus must not invoke the known-generator oracle");

        byte[] auto = SparCodec.compress(input, SparCodec.Mode.AUTO);
        assertArrayEquals(input, SparCodec.decompress(auto));
        assertTrue(auto.length <= analysis.archiveBytes(),
                "AUTO must consider the general map-0 formula candidate");
    }

    @Test
    void discoversShapesInFlatGeometryAndSyntheticUi() throws Exception {
        for (String name : new String[] {"synthetic/geometry-flat.bmp", "synthetic/ui-dashboard.bmp"}) {
            byte[] input = Files.readAllBytes(graphicImages().resolve(name));
            SceneDiscoveryFormula.Candidate candidate = SceneDiscoveryFormula.fit(input, 0, input.length);
            assertNotNull(candidate, name);
            assertTrue(candidate.parameters()[2] >= 3,
                    name + " should discover at least three shapes, found " + candidate.parameters()[2]);
            assertArrayEquals(candidate.generated(),
                    SceneDiscoveryFormula.restore(candidate.serialized(), input.length).generated(), name);
        }
    }

    private static Path graphicImages() {
        Path path = Path.of("graphic-image-data");
        return Files.isDirectory(path) ? path : Path.of("..", "graphic-image-data");
    }
}
