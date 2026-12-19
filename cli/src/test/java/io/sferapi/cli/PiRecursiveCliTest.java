package io.sferapi.cli;

import io.sferapi.core.PiRecursiveAnalysis;
import io.sferapi.core.SparCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PiRecursiveCliTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void customChunkOptionsAndManifestCommandRoundTripOneFile() throws Exception {
        Path input = temporaryDirectory.resolve("zeros.bin");
        Path archive = temporaryDirectory.resolve("zeros.spar");
        Path restored = temporaryDirectory.resolve("restored.bin");
        Files.write(input, new byte[1024]);

        SferaCli.main(new String[]{"compress", input.toString(), archive.toString(), "pi-recursive",
                "--chunk-size", "128", "--search-limit", "128", "--max-depth", "3", "--sectors", "360"});
        PiRecursiveAnalysis analysis = SparCodec.analyzePiRecursive(Files.readAllBytes(archive));
        assertEquals(8, analysis.chunks().size());
        assertEquals(128, analysis.chunkSize());
        assertEquals(3, analysis.maxDepth());

        SferaCli.main(new String[]{"pi-recursive-info", archive.toString()});
        SferaCli.main(new String[]{"decompress", archive.toString(), restored.toString()});
        assertArrayEquals(Files.readAllBytes(input), Files.readAllBytes(restored));
    }
}
