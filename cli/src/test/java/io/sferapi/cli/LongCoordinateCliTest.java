package io.sferapi.cli;

import io.sferapi.core.LongCoordinateAnalysis;
import io.sferapi.core.SparCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LongCoordinateCliTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void coordinateInfoAndDecompressionUseOneRawValue() throws Exception {
        Path input = temporaryDirectory.resolve("input.bin");
        Path archive = temporaryDirectory.resolve("input.spar");
        Path restored = temporaryDirectory.resolve("restored.bin");
        Files.write(input, new byte[4096]);

        SferaCli.main(new String[]{"compress", input.toString(), archive.toString(), "long-coordinate"});
        LongCoordinateAnalysis analysis = SparCodec.analyzeLongCoordinate(Files.readAllBytes(archive));
        assertEquals(4096, analysis.originalBytes());
        assertEquals(1, analysis.coordinateCount());

        SferaCli.main(new String[]{"long-coordinate-info", archive.toString()});
        SferaCli.main(new String[]{"decompress", archive.toString(), restored.toString()});
        assertArrayEquals(Files.readAllBytes(input), Files.readAllBytes(restored));
    }
}
