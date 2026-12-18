package io.sferapi.cli;

import io.sferapi.core.SparCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormulaAtlasTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void writesReportCandidateCsvAndPngForCorpus() throws Exception {
        Path corpus = temporaryDirectory.resolve("corpus");
        Files.createDirectories(corpus);
        byte[] periodic = new byte[4096];
        for (int index = 0; index < periodic.length; index++) {
            periodic[index] = (byte) (index % 31);
        }
        Files.write(corpus.resolve("periodic.bin"), periodic);
        Files.write(corpus.resolve("lcg.bin"), lcg16(4096));

        Path report = temporaryDirectory.resolve("atlas.md");
        Path images = temporaryDirectory.resolve("images");
        SferaCli.main(new String[]{"formula-report", corpus.toString(), report.toString(), images.toString()});

        String markdown = Files.readString(report);
        String candidates = Files.readString(temporaryDirectory.resolve("atlas-candidates.csv"));
        assertTrue(markdown.contains("### Выбранные блоки"));
        assertTrue(markdown.contains("lcg16"));
        assertTrue(candidates.contains("total_bytes,selected"));
        assertTrue(candidates.contains(",true"));
        assertNotNull(ImageIO.read(images.resolve("periodic.bin.png").toFile()));
        assertNotNull(ImageIO.read(images.resolve("lcg.bin.png").toFile()));
    }

    @Test
    void visualizesCheckedFormulaArchive() throws Exception {
        byte[] original = lcg16(4096);
        Path input = temporaryDirectory.resolve("lcg.bin");
        Path archive = temporaryDirectory.resolve("lcg.spar");
        Path output = temporaryDirectory.resolve("archive-atlas.png");
        Files.write(input, original);
        Files.write(archive, SparCodec.compress(original, SparCodec.Mode.SPHERE_FORMULA));

        SferaCli.main(new String[]{"formula-visualize", archive.toString(), output.toString()});

        assertTrue(Files.size(output) > 10_000);
        assertNotNull(ImageIO.read(output.toFile()));
    }

    private static byte[] lcg16(int bytes) {
        byte[] result = new byte[bytes];
        int state = 0x4D53;
        for (int position = 0; position < bytes; position += 2) {
            result[position] = (byte) (state >>> 8);
            result[position + 1] = (byte) state;
            state = (20_077 * state + 12_345) & 0xFFFF;
        }
        return result;
    }
}
