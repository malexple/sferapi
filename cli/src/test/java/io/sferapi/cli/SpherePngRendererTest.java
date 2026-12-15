package io.sferapi.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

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
}
