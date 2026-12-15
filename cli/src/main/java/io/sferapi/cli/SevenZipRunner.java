package io.sferapi.cli;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Optional external 7-Zip process used only for reproducible baseline measurements. */
final class SevenZipRunner {
    private final String executable;
    private final String version;

    private SevenZipRunner(String executable, String version) {
        this.executable = executable;
        this.version = version;
    }

    static Optional<SevenZipRunner> detect() {
        String configured = System.getenv("SFERAPI_7ZIP");
        if (configured != null && !configured.isBlank()) {
            Optional<SevenZipRunner> runner = probe(configured);
            if (runner.isPresent()) {
                return runner;
            }
        }

        for (String candidate : List.of("7z", "7zz", "7za",
                "C:\\Program Files\\7-Zip\\7z.exe",
                "C:\\Program Files (x86)\\7-Zip\\7z.exe")) {
            Optional<SevenZipRunner> runner = probe(candidate);
            if (runner.isPresent()) {
                return runner;
            }
        }
        return Optional.empty();
    }

    String version() {
        return version;
    }

    byte[] compress(byte[] input, String method) throws Exception {
        Path directory = Files.createTempDirectory("sferapi-7z-compress-");
        try {
            Files.write(directory.resolve("input.bin"), input);
            Path archive = directory.resolve("archive.7z");
            List<String> command = new ArrayList<>(List.of(
                    executable, "a", "-t7z", "-mx=9", "-ms=on", "-m0=" + method,
                    "-bso0", "-bsp0", archive.toString(), "input.bin"));
            run(command, directory);
            return Files.readAllBytes(archive);
        } finally {
            deleteRecursively(directory);
        }
    }

    byte[] decompress(byte[] archiveBytes) throws Exception {
        Path directory = Files.createTempDirectory("sferapi-7z-extract-");
        try {
            Path archive = directory.resolve("archive.7z");
            Files.write(archive, archiveBytes);
            Path extracted = directory.resolve("out");
            Files.createDirectories(extracted);
            run(List.of(executable, "x", archive.toString(), "-o" + extracted, "-y", "-bso0", "-bsp0"), directory);
            Path restored = extracted.resolve("input.bin");
            if (!Files.isRegularFile(restored)) {
                throw new IOException("7-Zip did not restore the expected input.bin");
            }
            return Files.readAllBytes(restored);
        } finally {
            deleteRecursively(directory);
        }
    }

    private static Optional<SevenZipRunner> probe(String executable) {
        try {
            Process process = new ProcessBuilder(executable, "i")
                    .redirectErrorStream(true)
                    .start();
            byte[] output = process.getInputStream().readNBytes(8192);
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return Optional.empty();
            }
            String text = new String(output, StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0 || !text.contains("7-Zip")) {
                return Optional.empty();
            }
            String firstLine = text.lines().findFirst().orElse("7-Zip");
            return Optional.of(new SevenZipRunner(executable, firstLine));
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private static void run(List<String> command, Path directory) throws Exception {
        Process process = new ProcessBuilder(command)
                .directory(directory.toFile())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        if (!process.waitFor(120, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("7-Zip process timed out");
        }
        if (process.exitValue() != 0) {
            throw new IOException("7-Zip exited with code " + process.exitValue());
        }
    }

    private static void deleteRecursively(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Temporary benchmark files are best-effort cleaned.
                }
            });
        } catch (IOException ignored) {
            // Temporary benchmark files are best-effort cleaned.
        }
    }
}
