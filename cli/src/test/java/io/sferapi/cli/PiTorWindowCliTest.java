package io.sferapi.cli;

import io.sferapi.core.PiTorWindowAnalysis;
import io.sferapi.core.SparCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PiTorWindowCliTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void compressInfoAndDecompressUseInverseBbpWindow() throws Exception {
        Path input = temporaryDirectory.resolve("index.bin");
        Path archive = temporaryDirectory.resolve("index.spar");
        Path restored = temporaryDirectory.resolve("restored.bin");
        Files.write(input, new byte[]{0, 0, 20});

        SferaCli.main(new String[]{"compress", input.toString(), archive.toString(),
                "pi-tor-window", "--anchor-exponent", "4", "--radius", "10"});
        PiTorWindowAnalysis analysis = SparCodec.analyzePiTorWindow(Files.readAllBytes(archive));
        assertEquals(4, analysis.anchorExponent());
        assertEquals(21, analysis.candidateCount());
        assertEquals(3, analysis.originalBytes());

        SferaCli.main(new String[]{"pi-tor-window-info", archive.toString()});
        SferaCli.main(new String[]{"decompress", archive.toString(), restored.toString()});
        assertArrayEquals(Files.readAllBytes(input), Files.readAllBytes(restored));
    }
}
