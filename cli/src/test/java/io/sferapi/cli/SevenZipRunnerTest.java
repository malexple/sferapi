package io.sferapi.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SevenZipRunnerTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "SFERAPI_7ZIP", matches = ".+")
    void externalSevenZipRoundTripsBothBenchmarkMethods() throws Exception {
        SevenZipRunner runner = SevenZipRunner.detect().orElseThrow();
        byte[] input = "7-Zip baseline\ncorpus\n".repeat(100).getBytes(StandardCharsets.UTF_8);
        for (String method : new String[]{"LZMA2", "PPMd"}) {
            byte[] archive = runner.compress(input, method);
            assertTrue(archive.length > 0);
            assertArrayEquals(input, runner.decompress(archive));
        }
    }
}
