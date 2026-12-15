package io.sferapi.cli;

import io.sferapi.core.ArchiveInfo;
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
    private SferaCli() {
    }

    public static void main(String[] args) {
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
            case "compress" -> {
                requireArguments(args, 3, 4);
                SparCodec.Mode mode = args.length == 4 ? SparCodec.Mode.parse(args[3]) : SparCodec.Mode.AUTO;
                byte[] original = Files.readAllBytes(Path.of(args[1]));
                byte[] archive = SparCodec.compress(original, mode);
                Files.write(Path.of(args[2]), archive);
                ArchiveInfo info = SparCodec.inspect(archive);
                System.out.printf(Locale.ROOT,
                        "%s: %d -> %d bytes; codec=%s; map=%d; ratio=%.4f%n",
                        args[1], original.length, archive.length, info.codec().cliName(), info.mapId(), ratio(archive.length, original.length));
            }
            case "decompress" -> {
                requireArguments(args, 3, 3);
                byte[] archive = Files.readAllBytes(Path.of(args[1]));
                byte[] restored = SparCodec.decompress(archive);
                Files.write(Path.of(args[2]), restored);
                System.out.printf(Locale.ROOT, "%s: restored %d bytes; CRC32C verified%n", args[2], restored.length);
            }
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
        System.out.println("SferaPi 0.1.0 — SPAR research codec");
        System.out.println("Usage:");
        System.out.println("  compress <input> <output.spar> [auto|raw|deflate|sphere]");
        System.out.println("  decompress <input.spar> <output>");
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
