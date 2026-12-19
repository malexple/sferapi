package io.sferapi.cli;

import io.sferapi.core.Codec;
import io.sferapi.core.SparCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpherePngRendererTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void writesReadablePngWithSphereAndRoute() throws Exception {
        Path output = temporaryDirectory.resolve("sphere.png");
        byte[] input = "ABABAB — сфера и маршрут\n".repeat(8).getBytes(StandardCharsets.UTF_8);

        SpherePngRenderer.write(output, input, 0, 64, "test.txt", null);

        assertTrue(Files.size(output) > 10_000);
        BufferedImage image = ImageIO.read(output.toFile());
        assertNotNull(image);
        assertEquals(1600, image.getWidth());
        assertEquals(1000, image.getHeight());
    }

    @Test
    void commandLineAcceptsHyphenatedCodecModes() throws Exception {
        Path input = temporaryDirectory.resolve("input.txt");
        byte[] original = "abcdefgh — сферический маршрут\n".repeat(64).getBytes(StandardCharsets.UTF_8);
        Files.write(input, original);

        String[][] modes = {
                {"sphere-context", "SPHERE_CONTEXT"},
                {"sphere-match", "SPHERE_MATCH"},
                {"sphere-match-adaptive", "SPHERE_MATCH_ADAPTIVE"},
                {"sphere-formula", "SPHERE_FORMULA"},
                {"sphere-formula-oracle", "SPHERE_FORMULA"},
                {"pi-recursive", "PI_RECURSIVE"},
                {"long-coordinate", "LONG_COORDINATE"}
        };
        for (String[] mode : modes) {
            Path archive = temporaryDirectory.resolve(mode[0] + ".spar");
            Path restored = temporaryDirectory.resolve(mode[0] + ".txt");

            SferaCli.main(new String[]{"compress", input.toString(), archive.toString(), mode[0]});
            assertEquals(Codec.valueOf(mode[1]), SparCodec.inspect(Files.readAllBytes(archive)).codec());
            SferaCli.main(new String[]{"decompress", archive.toString(), restored.toString()});

            assertArrayEquals(original, Files.readAllBytes(restored));
        }
    }

    @Test
    void visualizesFormulaArchiveAfterCheckedDecompression() throws Exception {
        Path input = temporaryDirectory.resolve("formula.txt");
        Path archive = temporaryDirectory.resolve("formula.spar");
        Path image = temporaryDirectory.resolve("formula.png");
        Files.write(input, "formula-route-".repeat(100).getBytes(StandardCharsets.US_ASCII));

        SferaCli.main(new String[]{"compress", input.toString(), archive.toString(), "sphere-formula"});
        SferaCli.main(new String[]{"visualize", archive.toString(), image.toString(), "0", "32"});

        assertEquals(Codec.SPHERE_FORMULA, SparCodec.inspect(Files.readAllBytes(archive)).codec());
        assertNotNull(ImageIO.read(image.toFile()));
    }
}
