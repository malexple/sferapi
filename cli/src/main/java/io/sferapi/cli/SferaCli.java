package io.sferapi.cli;

import io.sferapi.core.ArchiveInfo;
import io.sferapi.core.Codec;
import io.sferapi.core.DeflateCodec;
import io.sferapi.core.SparCodec;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Command-line entry point for experiments with SPAR. */
public final class SferaCli {
    private static final int DEFAULT_VISUALIZATION_STEPS = 160;

    private SferaCli() {
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        try {
            run(args);
        } catch (Exception exception) {
            System.err.println("Error: " + exception.getMessage());
            System.err.println();
            printUsage();
            System.exit(1);
        }
    }

    private static void run(String[] args) throws Exception {
        if (args.length == 0 || "help".equals(args[0]) || "--help".equals(args[0])) {
            printUsage();
            return;
        }

        switch (args[0]) {
            case "compress" -> compress(args);
            case "decompress" -> {
                requireArguments(args, 3, 3);
                byte[] archive = Files.readAllBytes(Path.of(args[1]));
                byte[] restored = SparCodec.decompress(archive);
                Files.write(Path.of(args[2]), restored);
                System.out.printf(Locale.ROOT, "%s: restored %d bytes; CRC32C verified%n", args[2], restored.length);
            }
            case "visualize" -> visualize(args);
            case "bench" -> {
                if (args.length < 2) {
                    throw new IllegalArgumentException("bench requires at least one input file");
                }
                for (int index = 1; index < args.length; index++) {
                    benchmark(Path.of(args[index]));
                }
            }
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    private static void compress(String[] args) throws Exception {
        if (args.length < 3) {
            throw new IllegalArgumentException("compress requires input and output paths");
        }

        int index = 3;
        SparCodec.Mode mode = SparCodec.Mode.AUTO;
        if (index < args.length && !args[index].startsWith("--")) {
            mode = SparCodec.Mode.parse(args[index++]);
        }

        Path image = null;
        int steps = DEFAULT_VISUALIZATION_STEPS;
        while (index < args.length) {
            switch (args[index++]) {
                case "--image" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--image requires a PNG output path");
                    }
                    image = Path.of(args[index++]);
                }
                case "--steps" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--steps requires a positive integer");
                    }
                    steps = parsePositiveInt(args[index++], "steps");
                }
                default -> throw new IllegalArgumentException("Unknown compress option: " + args[index - 1]);
            }
        }

        byte[] original = Files.readAllBytes(Path.of(args[1]));
        byte[] archive = SparCodec.compress(original, mode);
        Files.write(Path.of(args[2]), archive);
        ArchiveInfo info = SparCodec.inspect(archive);
        System.out.printf(Locale.ROOT,
                "%s: %d -> %d bytes; codec=%s; map=%d; ratio=%.4f%n",
                args[1], original.length, archive.length, info.codec().cliName(), info.mapId(),
                ratio(archive.length, original.length));

        if (image != null) {
            int mapId = info.codec() == Codec.SPHERE ? info.mapId() : 0;
            SpherePngRenderer.write(image, original, mapId, steps, args[1], info);
            System.out.printf(Locale.ROOT, "Sphere image: %s; map=%d; steps=%d%n", image, mapId, steps);
        }
    }

    private static void visualize(String[] args) throws Exception {
        requireArguments(args, 3, 5);
        Path inputPath = Path.of(args[1]);
        byte[] input = Files.readAllBytes(inputPath);
        ArchiveInfo archiveInfo = isSpar(input) ? SparCodec.inspect(input) : null;
        byte[] original = archiveInfo == null ? input : SparCodec.decompress(input);

        int defaultMap = archiveInfo != null && archiveInfo.codec() == Codec.SPHERE ? archiveInfo.mapId() : 0;
        int mapId = args.length >= 4 ? parseMapId(args[3]) : defaultMap;
        int steps = args.length >= 5 ? parsePositiveInt(args[4], "steps") : DEFAULT_VISUALIZATION_STEPS;
        Path output = Path.of(args[2]);
        SpherePngRenderer.write(output, original, mapId, steps, inputPath.toString(), archiveInfo);
        System.out.printf(Locale.ROOT, "Sphere image: %s; map=%d; bytes=%d; steps=%d%n",
                output, mapId, original.length, steps);
    }

    private static boolean isSpar(byte[] input) {
        return input.length >= 4 && input[0] == 'S' && input[1] == 'P' && input[2] == 'A' && input[3] == 'R';
    }

    private static int parseMapId(String value) {
        int mapId = parsePositiveInt(value, "map id");
        if (mapId > 255) {
            throw new IllegalArgumentException("Map id must be in range 0..255");
        }
        return mapId;
    }

    private static int parsePositiveInt(String value, String name) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0) {
                throw new IllegalArgumentException(name + " must be non-negative");
            }
            if ("steps".equals(name) && parsed == 0) {
                throw new IllegalArgumentException("steps must be positive");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid " + name + ": " + value, exception);
        }
    }

    private static void benchmark(Path path) throws Exception {
        byte[] original = Files.readAllBytes(path);
        List<Measurement> measurements = new ArrayList<>();
        measurements.add(measure("Raw", original, value -> value, value -> value));
        measurements.add(measure("Deflate", original, DeflateCodec::compress,
                value -> DeflateCodec.decompress(value, original.length)));
        measurements.add(measure("GZIP", original, SferaCli::gzip, SferaCli::gunzip));
        measurements.add(measure("SPAR-deflate", original,
                value -> SparCodec.compress(value, SparCodec.Mode.DEFLATE), SparCodec::decompress));
        measurements.add(measure("SPAR-sphere", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE), SparCodec::decompress));
        measurements.add(measure("SPAR-auto", original, SparCodec::compress, SparCodec::decompress));

        System.out.printf("%nFile: %s (%d bytes)%n", path, original.length);
        System.out.printf("%-14s %12s %9s %12s %12s %s%n",
                "method", "bytes", "ratio", "encode ms", "decode ms", "roundtrip");
        for (Measurement measurement : measurements) {
            System.out.printf(Locale.ROOT, "%-14s %12d %9.4f %12.3f %12.3f %s%n",
                    measurement.name(), measurement.bytes(), ratio(measurement.bytes(), original.length),
                    measurement.encodeMillis(), measurement.decodeMillis(), measurement.roundtrip() ? "OK" : "FAILED");
        }
    }

    private static Measurement measure(String name, byte[] original, Encoder encoder, Decoder decoder) throws Exception {
        long encodeStart = System.nanoTime();
        byte[] encoded = encoder.encode(original);
        double encodeMillis = (System.nanoTime() - encodeStart) / 1_000_000.0;

        long decodeStart = System.nanoTime();
        byte[] decoded = decoder.decode(encoded);
        double decodeMillis = (System.nanoTime() - decodeStart) / 1_000_000.0;

        return new Measurement(name, encoded.length, encodeMillis, decodeMillis, Arrays.equals(original, decoded));
    }

    private static byte[] gzip(byte[] input) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
            gzip.write(input);
        }
        return output.toByteArray();
    }

    private static byte[] gunzip(byte[] input) throws Exception {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(input))) {
            return gzip.readAllBytes();
        }
    }

    private static double ratio(long compressed, long original) {
        return original == 0 ? 0.0 : (double) compressed / original;
    }

    private static void requireArguments(String[] args, int minimum, int maximum) {
        if (args.length < minimum || args.length > maximum) {
            throw new IllegalArgumentException("Invalid number of arguments for " + args[0]);
        }
    }

    private static void printUsage() {
        System.out.println("SferaPi 0.2.0 — SPAR research codec");
        System.out.println("Usage:");
        System.out.println("  compress <input> <output.spar> [auto|raw|deflate|sphere] [--image sphere.png] [--steps N]");
        System.out.println("  decompress <input.spar> <output>");
        System.out.println("  visualize <input|archive.spar> <sphere.png> [mapId] [steps]");
        System.out.println("  bench <input> [more inputs...]");
    }

    @FunctionalInterface
    private interface Encoder {
        byte[] encode(byte[] input) throws Exception;
    }

    @FunctionalInterface
    private interface Decoder {
        byte[] decode(byte[] input) throws Exception;
    }

    private record Measurement(
            String name,
            int bytes,
            double encodeMillis,
            double decodeMillis,
            boolean roundtrip
    ) {
    }
}
