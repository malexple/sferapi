package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaCorpusTest {
    @Test
    void roundTripsWholeCorpusAndAutoNeverExceedsFormula() throws Exception {
        Path corpus = Path.of("benchmark-data");
        if (!Files.isDirectory(corpus)) {
            corpus = Path.of("..", "benchmark-data");
        }
        assertTrue(Files.isDirectory(corpus), "benchmark-data directory is required for the corpus test");
        List<Path> files;
        try (Stream<Path> paths = Files.walk(corpus)) {
            files = paths.filter(Files::isRegularFile)
                    .filter(path -> !path.getFileName().toString().equals("manifest.csv"))
                    .filter(path -> !path.getFileName().toString().equals("README.md"))
                    .sorted()
                    .toList();
        }
        assertTrue(files.size() >= 23, "17 original and at least 6 procedural files are expected");

        for (Path file : files) {
            byte[] original = Files.readAllBytes(file);
            byte[] formula = SparCodec.compress(original, SparCodec.Mode.SPHERE_FORMULA);
            byte[] autoMapZero = SphereFormulaCodec.compress(original, 0);
            byte[] auto = SparCodec.compress(original, SparCodec.Mode.AUTO);
            assertArrayEquals(original, SparCodec.decompress(formula), "formula: " + file);
            assertArrayEquals(original, SparCodec.decompress(auto), "auto: " + file);
            assertTrue(auto.length <= autoMapZero.length + SparCodec.HEADER_SIZE,
                    "AUTO regression against map-0 formula on " + file);
            assertTrue(auto.length <= original.length + SparCodec.HEADER_SIZE,
                    "AUTO exceeded raw on " + file);
        }
    }
}
