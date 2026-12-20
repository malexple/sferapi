package io.sferapi.cli;

import io.sferapi.core.ArchiveInfo;
import io.sferapi.core.Codec;
import io.sferapi.core.DeflateCodec;
import io.sferapi.core.FormulaAnalysis;
import io.sferapi.core.LongCoordinateAnalysis;
import io.sferapi.core.PiRecursiveAnalysis;
import io.sferapi.core.PiRecursiveOptions;
import io.sferapi.core.PiTorWindowAnalysis;
import io.sferapi.core.PiTorWindowOptions;
import io.sferapi.core.SparCodec;
import io.sferapi.core.SphereRouteTransform;
import io.sferapi.core.SphereRouteTransform.RouteMetrics;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import io.sferapi.core.CostBreakdown;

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
            case "pi-recursive-info" -> piRecursiveInfo(args);
            case "long-coordinate-info" -> longCoordinateInfo(args);
            case "pi-tor-window-info" -> piTorWindowInfo(args);
            case "bench" -> {
                if (args.length < 2) {
                    throw new IllegalArgumentException("bench requires at least one input file");
                }
                SevenZipRunner sevenZip = SevenZipRunner.detect().orElse(null);
                if (sevenZip == null) {
                    System.out.println("7-Zip not found; set SFERAPI_7ZIP to its executable to enable LZMA2/PPMd baselines.");
                }
                for (int index = 1; index < args.length; index++) {
                    benchmark(Path.of(args[index]), sevenZip);
                }
            }
            case "report" -> {
                requireArguments(args, 3, 3);
                writeReport(Path.of(args[1]), Path.of(args[2]), SevenZipRunner.detect().orElse(null));
            }
            case "route-quality" -> routeQuality(args);
            case "route-report" -> {
                requireArguments(args, 3, 3);
                writeRouteReport(Path.of(args[1]), Path.of(args[2]));
            }
            case "cost" -> {
                requireArguments(args, 2, 2);
                Path file = Path.of(args[1]);
                byte[] original = Files.readAllBytes(file);
                System.out.printf(Locale.ROOT, "%nFile: %s (%d bytes)%n", file, original.length);
                printCost(SparCodec.analyzeAdaptive(original));
            }
            case "cost-report" -> {
                requireArguments(args, 3, 3);
                writeCostReport(Path.of(args[1]), Path.of(args[2]));
            }
            case "formula-report" -> {
                requireArguments(args, 3, 4);
                writeFormulaReport(Path.of(args[1]), Path.of(args[2]),
                        args.length == 4 ? Path.of(args[3]) : null, false);
            }
            case "formula-oracle-report" -> {
                requireArguments(args, 3, 4);
                writeFormulaReport(Path.of(args[1]), Path.of(args[2]),
                        args.length == 4 ? Path.of(args[3]) : null, true);
            }
            case "formula-visualize" -> formulaVisualize(args, false);
            case "formula-oracle-visualize" -> formulaVisualize(args, true);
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
        PiRecursiveOptions piDefaults = PiRecursiveOptions.defaults();
        int chunkSize = piDefaults.chunkSize();
        int searchLimit = piDefaults.searchLimit();
        int maxDepth = piDefaults.maxDepth();
        int sectors = piDefaults.sectors();
        boolean customPiOptions = false;
        PiTorWindowOptions torDefaults = PiTorWindowOptions.defaults();
        long anchorExponent = torDefaults.anchorExponent();
        int torRadius = torDefaults.radius();
        boolean customTorOptions = false;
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
                    steps = parseNonNegativeInt(args[index++], "steps");
                }
                case "--chunk-size" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--chunk-size requires a byte count");
                    }
                    chunkSize = parseNonNegativeInt(args[index++], "chunk size");
                    customPiOptions = true;
                }
                case "--search-limit" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--search-limit requires an index count");
                    }
                    searchLimit = parseNonNegativeInt(args[index++], "search limit");
                    customPiOptions = true;
                }
                case "--max-depth" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--max-depth requires an iteration count");
                    }
                    maxDepth = parseNonNegativeInt(args[index++], "maximum depth");
                    customPiOptions = true;
                }
                case "--sectors" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--sectors requires a sector count");
                    }
                    sectors = parseNonNegativeInt(args[index++], "sectors");
                    customPiOptions = true;
                }
                case "--anchor-exponent" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--anchor-exponent requires a non-negative exponent");
                    }
                    anchorExponent = parseNonNegativeLong(args[index++], "anchor exponent");
                    customTorOptions = true;
                }
                case "--radius" -> {
                    if (index >= args.length) {
                        throw new IllegalArgumentException("--radius requires a candidate radius");
                    }
                    torRadius = parseNonNegativeInt(args[index++], "radius");
                    customTorOptions = true;
                }
                default -> throw new IllegalArgumentException("Unknown compress option: " + args[index - 1]);
            }
        }

        byte[] original = Files.readAllBytes(Path.of(args[1]));
        if (customPiOptions && mode != SparCodec.Mode.PI_RECURSIVE) {
            throw new IllegalArgumentException("Pi chunk/search options require pi-recursive mode");
        }
        if (customTorOptions && mode != SparCodec.Mode.PI_TOR_WINDOW) {
            throw new IllegalArgumentException("Anchor/radius options require pi-tor-window mode");
        }
        byte[] archive;
        if (mode == SparCodec.Mode.PI_RECURSIVE) {
            archive = SparCodec.compressPiRecursive(original,
                    new PiRecursiveOptions(chunkSize, searchLimit, maxDepth, sectors));
        } else if (mode == SparCodec.Mode.PI_TOR_WINDOW) {
            archive = SparCodec.compressPiTorWindow(original,
                    new PiTorWindowOptions(anchorExponent, torRadius));
        } else {
            archive = SparCodec.compress(original, mode);
        }
        Files.write(Path.of(args[2]), archive);
        ArchiveInfo info = SparCodec.inspect(archive);
        System.out.printf(Locale.ROOT,
                "%s: %d -> %d bytes; codec=%s; map=%d; ratio=%.4f%n",
                args[1], original.length, archive.length, info.codec().cliName(), info.mapId(),
                ratio(archive.length, original.length));

        if (info.codec() == Codec.PI_RECURSIVE) {
            PiRecursiveAnalysis analysis = SparCodec.analyzePiRecursive(archive);
            long direct = analysis.chunks().stream().filter(chunk -> chunk.method() == 1).count();
            long recursive = analysis.chunks().stream().filter(chunk -> chunk.method() == 2).count();
            System.out.printf(Locale.ROOT,
                    "Pi manifest: chunks=%d; chunkSize=%d; searchLimit=%d; maxDepth=%d; sectors=%d; direct=%d; recursive=%d%n",
                    analysis.chunks().size(), analysis.chunkSize(), analysis.searchLimit(), analysis.maxDepth(),
                    analysis.sectors(), direct, recursive);
        }

        if (info.codec() == Codec.LONG_COORDINATE) {
            LongCoordinateAnalysis analysis = SparCodec.analyzeLongCoordinate(archive);
            System.out.printf(Locale.ROOT,
                    "Long coordinates: numericBits=%d; coordinates=%d; capacity=2^%d; packed=%d; stored=%d; method=%s%n",
                    analysis.numericBits(), analysis.coordinateCount(), analysis.sectorsPerSpiralBits(),
                    analysis.packedCoordinateBytes(), analysis.storedCoordinateBytes(), analysis.methodName());
        }

        if (info.codec() == Codec.PI_TOR_WINDOW) {
            PiTorWindowAnalysis analysis = SparCodec.analyzePiTorWindow(archive);
            System.out.printf(Locale.ROOT,
                    "Pi T1 window: t1=%s +/- %d; candidates=%d; pi=(%s,%s,%s); rank=%d; BBP-bound=%d; S=%s; T1=%s%n",
                    analysis.anchor(), analysis.radius(), analysis.candidateCount(), analysis.leftPi(),
                    analysis.centerPi(), analysis.rightPi(), analysis.collisionRank(),
                    analysis.bbpWorkBound(), analysis.spiralCapacity(), analysis.t1Capacity());
        }

        if (image != null) {
            int mapId = isSphere(info.codec()) ? info.mapId() : 0;
            SpherePngRenderer.write(image, original, mapId, steps, args[1], info);
            System.out.printf(Locale.ROOT, "Sphere image: %s; map=%d; steps=%d%n", image, mapId, steps);
        }
    }

    private static void piRecursiveInfo(String[] args) throws Exception {
        requireArguments(args, 2, 2);
        byte[] archive = Files.readAllBytes(Path.of(args[1]));
        PiRecursiveAnalysis analysis = SparCodec.analyzePiRecursive(archive);
        System.out.printf(Locale.ROOT,
                "One logical file: chunks=%d; chunkSize=%d; searchLimit=%d; maxDepth=%d; sectors=%d%n",
                analysis.chunks().size(), analysis.chunkSize(), analysis.searchLimit(),
                analysis.maxDepth(), analysis.sectors());
        System.out.printf("%8s %14s %13s %12s %7s %12s%n",
                "chunk", "original bytes", "payload bytes", "method", "depth", "CRC32C");
        for (PiRecursiveAnalysis.Chunk chunk : analysis.chunks()) {
            System.out.printf(Locale.ROOT, "%8d %14d %13d %12s %7d %08x%n",
                    chunk.index(), chunk.originalBytes(), chunk.payloadBytes(), chunk.methodName(),
                    chunk.depth(), chunk.crc32c());
        }
    }

    private static void longCoordinateInfo(String[] args) throws Exception {
        requireArguments(args, 2, 2);
        byte[] archive = Files.readAllBytes(Path.of(args[1]));
        LongCoordinateAnalysis analysis = SparCodec.analyzeLongCoordinate(archive);
        System.out.printf(Locale.ROOT,
                "Raw=%d bytes; numeric=%d bits; coordinates=%d; capacity=2^%d; packed=%d; stored=%d; method=%s%n",
                analysis.originalBytes(), analysis.numericBits(), analysis.coordinateCount(),
                analysis.sectorsPerSpiralBits(), analysis.packedCoordinateBytes(),
                analysis.storedCoordinateBytes(), analysis.methodName());
    }

    private static void piTorWindowInfo(String[] args) throws Exception {
        requireArguments(args, 2, 2);
        byte[] archive = Files.readAllBytes(Path.of(args[1]));
        PiTorWindowAnalysis analysis = SparCodec.analyzePiTorWindow(archive);
        System.out.printf(Locale.ROOT,
                "Raw=%d bytes; t1=%s +/- %d; candidates=%d; pi[i-1]=%s; pi[i]=%s; pi[i+1]=%s; rank=%d%n",
                analysis.originalBytes(), analysis.anchor(), analysis.radius(), analysis.candidateCount(),
                analysis.leftPi(), analysis.centerPi(), analysis.rightPi(), analysis.collisionRank());
        System.out.printf(Locale.ROOT, "S=%s; T1=%s (symbolic); BBP O(index) bound=%d; payload=%d bytes%n",
                analysis.spiralCapacity(), analysis.t1Capacity(), analysis.bbpWorkBound(), analysis.payloadBytes());
    }

    private static void visualize(String[] args) throws Exception {
        requireArguments(args, 3, 5);
        Path inputPath = Path.of(args[1]);
        byte[] input = Files.readAllBytes(inputPath);
        ArchiveInfo archiveInfo = isSpar(input) ? SparCodec.inspect(input) : null;
        byte[] original = archiveInfo == null ? input : SparCodec.decompress(input);

        int defaultMap = archiveInfo != null && isSphere(archiveInfo.codec()) ? archiveInfo.mapId() : 0;
        int mapId = args.length >= 4 ? parseMapId(args[3]) : defaultMap;
        int steps = args.length >= 5 ? parseNonNegativeInt(args[4], "steps") : DEFAULT_VISUALIZATION_STEPS;
        Path output = Path.of(args[2]);
        SpherePngRenderer.write(output, original, mapId, steps, inputPath.toString(), archiveInfo);
        System.out.printf(Locale.ROOT, "Sphere image: %s; map=%d; bytes=%d; steps=%d%n",
                output, mapId, original.length, steps);
    }

    private static boolean isSpar(byte[] input) {
        return input.length >= 4 && input[0] == 'S' && input[1] == 'P' && input[2] == 'A' && input[3] == 'R';
    }

    private static boolean isSphere(Codec codec) {
        return codec == Codec.SPHERE || codec == Codec.SPHERE_CONTEXT || codec == Codec.SPHERE_MATCH
                || codec == Codec.SPHERE_MATCH_ADAPTIVE || codec == Codec.SPHERE_FORMULA;
    }

    private static int parseMapId(String value) {
        int mapId = parseNonNegativeInt(value, "map id");
        if (mapId > 255) {
            throw new IllegalArgumentException("Map id must be in range 0..255");
        }
        return mapId;
    }

    private static int parseNonNegativeInt(String value, String name) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || ("steps".equals(name) && parsed == 0)) {
                throw new IllegalArgumentException(name + " must be positive" + ("steps".equals(name) ? "" : " or zero"));
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid " + name + ": " + value, exception);
        }
    }

    private static long parseNonNegativeLong(String value, String name) {
        try {
            long parsed = Long.parseLong(value);
            if (parsed < 0) {
                throw new IllegalArgumentException(name + " must be zero or positive");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid " + name + ": " + value, exception);
        }
    }

    private static void benchmark(Path path, SevenZipRunner sevenZip) throws Exception {
        byte[] original = Files.readAllBytes(path);
        List<Measurement> measurements = measurements(original, sevenZip);
        System.out.printf("%nFile: %s (%d bytes)%n", path, original.length);
        printMeasurements(measurements, original.length);
    }

    private static List<Measurement> measurements(byte[] original, SevenZipRunner sevenZip) throws Exception {
        List<Measurement> measurements = new ArrayList<>();
        measurements.add(measure("Raw", original, value -> value, value -> value));
        measurements.add(measure("Deflate", original, DeflateCodec::compress,
                value -> DeflateCodec.decompress(value, original.length)));
        measurements.add(measure("GZIP", original, SferaCli::gzip, SferaCli::gunzip));
        measurements.add(measure("SPAR-deflate", original,
                value -> SparCodec.compress(value, SparCodec.Mode.DEFLATE), SparCodec::decompress));
        measurements.add(measure("SPAR-sphere", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE), SparCodec::decompress));
        measurements.add(measure("SPAR-context", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE_CONTEXT), SparCodec::decompress));
        measurements.add(measure("SPAR-match", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE_MATCH), SparCodec::decompress));
        measurements.add(measure("SPAR-adaptive", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE_MATCH_ADAPTIVE), SparCodec::decompress));
        measurements.add(measure("SPAR-formula", original,
                value -> SparCodec.compress(value, SparCodec.Mode.SPHERE_FORMULA), SparCodec::decompress));
        measurements.add(measure("SPAR-auto", original, SparCodec::compress, SparCodec::decompress));
        if (sevenZip != null) {
            measurements.add(measure("7z-LZMA2", original,
                    value -> sevenZip.compress(value, "LZMA2"), sevenZip::decompress));
            measurements.add(measure("7z-PPMd", original,
                    value -> sevenZip.compress(value, "PPMd"), sevenZip::decompress));
        }
        return measurements;
    }

    private static void printMeasurements(List<Measurement> measurements, int originalSize) {
        System.out.printf("%-14s %12s %9s %12s %12s %s%n",
                "method", "bytes", "ratio", "encode ms", "decode ms", "roundtrip");
        for (Measurement measurement : measurements) {
            System.out.printf(Locale.ROOT, "%-14s %12d %9.4f %12.3f %12.3f %s%n",
                    measurement.name(), measurement.bytes(), ratio(measurement.bytes(), originalSize),
                    measurement.encodeMillis(), measurement.decodeMillis(), measurement.roundtrip() ? "OK" : "FAILED");
        }
    }

    private static double percentOf(double part, double total) {
        return total == 0.0 ? 0.0 : part * 100.0 / total;
    }

    private static double perItem(double bits, long count) {
        return count == 0 ? 0.0 : bits / count;
    }

    private static void printCostLine(String name, double bits, double total) {
        System.out.printf(Locale.ROOT, "%-22s %12.0f bytes %6.1f%%%n", name, bits / 8.0, percentOf(bits, total));
    }

    private static void printCost(CostBreakdown cost) {
        double total = cost.totalBits();
        System.out.printf(Locale.ROOT, "payload %d bytes; modelled %.0f bytes%n", cost.payloadBytes(), total / 8.0);
        printCostLine("match/literal flags", cost.decisionBits(), total);
        printCostLine("literal ranks", cost.literalBits(), total);
        printCostLine("  right after match", cost.literalAfterMatchBits(), total);
        printCostLine("repeat/new source", cost.sourceBits(), total);
        printCostLine("distances", cost.distanceBits(), total);
        printCostLine("lengths", cost.lengthBits(), total);
        System.out.printf(Locale.ROOT, "literals %d: %.3f bits each; %d right after a match (%.3f bits each)%n",
                cost.literalCount(), perItem(cost.literalBits(), cost.literalCount()),
                cost.literalsAfterMatch(), perItem(cost.literalAfterMatchBits(), cost.literalsAfterMatch()));
        System.out.printf(Locale.ROOT, "matches %d: %d repeat, %d shorter than 4 bytes; cover %d bytes, average length %.1f%n",
                cost.matchCount(), cost.repMatchCount(), cost.shortMatchCount(), cost.matchedBytes(),
                cost.matchCount() == 0 ? 0.0 : (double) cost.matchedBytes() / cost.matchCount());
        if (cost.contextObservations() > 0) {
            System.out.printf(Locale.ROOT,
                    "context ranks: %d new-distance matches, %.1f%% found; distances %.0f -> %.0f bytes (%.1f%% of the modelled total)%n",
                    cost.contextObservations(),
                    percentOf(cost.contextHits(), cost.contextObservations()),
                    cost.contextActualBits() / 8.0, cost.contextEstimatedBits() / 8.0,
                    percentOf(cost.contextActualBits() - cost.contextEstimatedBits(), cost.totalBits()));
        }
    }

    private static void writeCostReport(Path corpus, Path output) throws Exception {
        StringBuilder markdown = new StringBuilder();
        markdown.append("# Разбивка стоимости SPAR-adaptive\n\n");
        markdown.append("Сформирован: ").append(Instant.now()).append("\n\n");
        markdown.append("Доли считаются от модельной стоимости (идеальные биты арифметического кодера). ")
                .append("Литералы кодируются рангом MTF в контексте предыдущего байта.\n\n");
        markdown.append("| Файл | Исходник | Payload | Литералы, % | Бит/литерал | Флаги, % | Источник, % | Расстояния, % | Длины, % | Литералов | Совпадений | Ср. длина | После match, % литералов | Ctx найден, % | Расстояния сейчас, байт | С рангами, байт | Экономия, % |\n");
        markdown.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (Path file : corpusFiles(corpus)) {
            byte[] original = Files.readAllBytes(file);
            CostBreakdown cost = SparCodec.analyzeAdaptive(original);
            double total = cost.totalBits();
            markdown.append('|').append(corpus.relativize(file).toString().replace('\\', '/')).append('|')
                    .append(original.length).append('|').append(cost.payloadBytes()).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", percentOf(cost.literalBits(), total))).append('|')
                    .append(String.format(Locale.ROOT, "%.3f", perItem(cost.literalBits(), cost.literalCount()))).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", percentOf(cost.decisionBits(), total))).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", percentOf(cost.sourceBits(), total))).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", percentOf(cost.distanceBits(), total))).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", percentOf(cost.lengthBits(), total))).append('|')
                    .append(cost.literalCount()).append('|').append(cost.matchCount()).append('|')
                    .append(String.format(Locale.ROOT, "%.1f",
                            cost.matchCount() == 0 ? 0.0 : (double) cost.matchedBytes() / cost.matchCount())).append('|')
                    .append(String.format(Locale.ROOT, "%.1f",
                            percentOf(cost.literalsAfterMatch(), cost.literalCount()))).append('|')
                    .append(String.format(Locale.ROOT, "%.1f",
                            percentOf(cost.contextHits(), cost.contextObservations()))).append('|')
                    .append(String.format(Locale.ROOT, "%.0f", cost.contextActualBits() / 8.0)).append('|')
                    .append(String.format(Locale.ROOT, "%.0f", cost.contextEstimatedBits() / 8.0)).append('|')
                    .append(String.format(Locale.ROOT, "%.1f",
                            percentOf(cost.contextActualBits() - cost.contextEstimatedBits(), cost.totalBits())))
                    .append("|\n");;
            System.out.println("Analysed " + file);
        }
        Path absolute = output.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        Files.writeString(output, markdown.toString(), StandardCharsets.UTF_8);
        System.out.println("Wrote " + output);
    }

    private static void writeReport(Path corpus, Path output, SevenZipRunner sevenZip) throws Exception {
        List<Path> files = corpusFiles(corpus);
        List<FileBenchmark> benchmarks = new ArrayList<>();
        for (Path file : files) {
            byte[] original = Files.readAllBytes(file);
            benchmarks.add(new FileBenchmark(corpus.relativize(file).toString().replace('\\', '/'),
                    original.length, measurements(original, sevenZip)));
            System.out.println("Measured " + file);
        }

        StringBuilder markdown = new StringBuilder();
        markdown.append("# Отчёт SferaPi по тестовому корпусу\n\n");
        markdown.append("Сформирован: ").append(Instant.now()).append("\n\n");
        markdown.append("Каталог данных: `").append(corpus).append("`.\n\n");
        markdown.append("Файлов: **").append(benchmarks.size()).append("**. Коэффициент = сжатый размер / исходный размер; меньше — лучше. ")
                .append("Все методы проверяются round-trip. Время 7-Zip включает запуск внешнего процесса.\n\n");
        markdown.append("**Общий benchmark:** generator-assisted family 12 исключена из `sphere-formula` и AUTO. ")
                .append("Её known-generator результаты измеряются только отдельной командой `formula-oracle-report` ")
                .append("и не входят в суммарные итоги этого отчёта.\n\n");
        markdown.append("- Java: `").append(System.getProperty("java.version")).append("`\n");
        markdown.append("- OS: `").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.arch")).append("`\n");
        markdown.append("- 7-Zip: `").append(sevenZip == null ? "not available" : sevenZip.version()).append("`\n\n");

        markdown.append("## Лучший результат по каждому файлу\n\n");
        markdown.append("| Файл | Исходник | Метод | Байт | Коэффициент | Round-trip |\n");
        markdown.append("|---|---:|---|---:|---:|---|\n");
        for (FileBenchmark benchmark : benchmarks) {
            Measurement winner = benchmark.measurements().stream()
                    .min(Comparator.comparingInt(Measurement::bytes)).orElseThrow();
            markdown.append('|').append(benchmark.file()).append('|')
                    .append(benchmark.originalSize()).append('|').append(winner.name()).append('|')
                    .append(winner.bytes()).append('|')
                    .append(String.format(Locale.ROOT, "%.4f", ratio(winner.bytes(), benchmark.originalSize()))).append('|')
                    .append(winner.roundtrip() ? "OK" : "FAILED").append("|\n");
        }

        markdown.append("\n## Эффект контекстного, match-, adaptive- и formula-кодирования\n\n");
        markdown.append("Все размеры в этой таблице включают одинаковый 28-байтовый заголовок SPAR. Отрицательная Δ означает уменьшение размера.\n\n");
        markdown.append("| Файл | SPAR-sphere | SPAR-context | SPAR-match | SPAR-adaptive | SPAR-formula | Δ adaptive/match | SPAR-deflate | Δ adaptive/deflate | SPAR-auto | adaptive, мс | auto, мс |\n");
        markdown.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (FileBenchmark benchmark : benchmarks) {
            Measurement sphere = measurement(benchmark, "SPAR-sphere");
            Measurement context = measurement(benchmark, "SPAR-context");
            Measurement match = measurement(benchmark, "SPAR-match");
            Measurement adaptive = measurement(benchmark, "SPAR-adaptive");
            Measurement formula = measurement(benchmark, "SPAR-formula");
            Measurement deflate = measurement(benchmark, "SPAR-deflate");
            Measurement auto = measurement(benchmark, "SPAR-auto");
            markdown.append('|').append(benchmark.file()).append('|')
                    .append(sphere.bytes()).append('|').append(context.bytes()).append('|')
                    .append(match.bytes()).append('|').append(adaptive.bytes()).append('|')
                    .append(formula.bytes()).append('|')
                    .append(String.format(Locale.ROOT, "%+d", adaptive.bytes() - match.bytes())).append('|')
                    .append(deflate.bytes()).append('|')
                    .append(String.format(Locale.ROOT, "%+d", adaptive.bytes() - deflate.bytes())).append('|')
                    .append(auto.bytes()).append('|')
                    .append(String.format(Locale.ROOT, "%.0f", adaptive.encodeMillis())).append('|')
                    .append(String.format(Locale.ROOT, "%.0f", auto.encodeMillis())).append("|\n");
        }

        markdown.append("\n## Суммарно по корпусу\n\n");
        markdown.append("| Метод | Байт | Кодирование, с |\n|---|---:|---:|\n");
        List<String> totalMethods = new ArrayList<>(List.of(
                "Deflate", "SPAR-deflate", "SPAR-context", "SPAR-match", "SPAR-adaptive", "SPAR-formula", "SPAR-auto"));
        if (sevenZip != null) {
            totalMethods.add("7z-LZMA2");
            totalMethods.add("7z-PPMd");
        }
        for (String method : totalMethods) {
            long totalBytes = 0;
            double totalMillis = 0.0;
            for (FileBenchmark benchmark : benchmarks) {
                Measurement item = measurement(benchmark, method);
                totalBytes += item.bytes();
                totalMillis += item.encodeMillis();
            }
            markdown.append('|').append(method).append('|').append(totalBytes).append('|')
                    .append(String.format(Locale.ROOT, "%.1f", totalMillis / 1000.0)).append("|\n");
        }

        markdown.append("\n## Подробные результаты\n");
        for (FileBenchmark benchmark : benchmarks) {
            markdown.append("\n### ").append(benchmark.file()).append("\n\n");
            markdown.append("Исходный размер: ").append(benchmark.originalSize()).append(" байт.\n\n");
            markdown.append("| Метод | Байт | Коэффициент | Кодирование, мс | Декодирование, мс | Round-trip |\n");
            markdown.append("|---|---:|---:|---:|---:|---|\n");
            for (Measurement measurement : benchmark.measurements()) {
                markdown.append('|').append(measurement.name()).append('|').append(measurement.bytes()).append('|')
                        .append(String.format(Locale.ROOT, "%.4f", ratio(measurement.bytes(), benchmark.originalSize()))).append('|')
                        .append(String.format(Locale.ROOT, "%.3f", measurement.encodeMillis())).append('|')
                        .append(String.format(Locale.ROOT, "%.3f", measurement.decodeMillis())).append('|')
                        .append(measurement.roundtrip() ? "OK" : "FAILED").append("|\n");
            }
        }
        markdown.append("\n## Ограничения сравнения\n\n")
                .append("Состав и происхождение файлов описаны в README каталога данных; выводы нельзя автоматически переносить на произвольные данные. ")
                .append("PNG, JPEG, MP4 и FFV1 уже содержат сжатие; BMP и YUV являются сырыми контрольными данными. ")
                .append("Однопроходные замеры времени не заменяют JMH. Итоговый размер включает контейнеры и их метаданные.\n");

        Path absolute = output.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        Files.writeString(output, markdown.toString(), StandardCharsets.UTF_8);
        System.out.println("Report: " + output + " (" + benchmarks.size() + " files)");
    }

    private static void formulaVisualize(String[] args, boolean generatorAssisted) throws Exception {
        requireArguments(args, 3, 4);
        Path inputPath = Path.of(args[1]);
        byte[] input = Files.readAllBytes(inputPath);
        ArchiveInfo archiveInfo = isSpar(input) ? SparCodec.inspect(input) : null;
        byte[] original = archiveInfo == null ? input : SparCodec.decompress(input);
        if (archiveInfo != null && archiveInfo.codec() != Codec.SPHERE_FORMULA) {
            throw new IllegalArgumentException("formula-visualize requires raw data or a sphere-formula archive");
        }
        int mapId = args.length == 4 ? parseMapId(args[3]) : archiveInfo == null ? 0 : archiveInfo.mapId();
        FormulaAnalysis analysis = generatorAssisted
                ? SparCodec.analyzeFormulaOracle(original, mapId) : SparCodec.analyzeFormula(original, mapId);
        Path output = Path.of(args[2]);
        FormulaPngRenderer.write(output, original, analysis, inputPath.toString());
        System.out.printf(Locale.ROOT,
                "%s: %s; map=%d; blocks=%d; archive=%d bytes%n",
                generatorAssisted ? "Known-generator formula atlas" : "Formula atlas",
                output, mapId, analysis.blocks().size(), analysis.archiveBytes());
    }

    private static void writeFormulaReport(
            Path corpus,
            Path output,
            Path imageDirectory,
            boolean generatorAssisted
    ) throws Exception {
        StringBuilder markdown = new StringBuilder();
        StringBuilder csv = new StringBuilder();
        csv.append("file,block,offset,length,family_id,family,residual_kind,residual,parameters,")
                .append("parameter_bytes,residual_bytes,total_bytes,selected\n");
        markdown.append(generatorAssisted ? "# SferaPi known-generator oracle atlas\n\n" : "# SferaPi formula atlas\n\n")
                .append("Сформирован: ").append(Instant.now()).append("\n\n");
        if (generatorAssisted) {
            markdown.append("**Known-generator proof-of-concept: family 12 использует заранее известные seed и структуру сцены. ")
                    .append("Эти результаты не входят в общий AUTO benchmark.**\n\n");
        } else {
            markdown.append("**Общий formula atlas:** generator-assisted family 12 не подгоняется и не участвует ")
                    .append("в выборе кандидатов. Для неё используется отдельный `formula-oracle-report`.\n\n");
        }
        markdown.append("Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. ")
                .append("Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. ")
                .append("H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.\n\n")
                .append("| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |\n")
                .append("|---|---:|---:|---:|---:|---:|---:|---|\n");

        List<Path> files = corpusFiles(corpus);
        for (Path file : files) {
            String relative = corpus.relativize(file).toString().replace('\\', '/');
            byte[] original = Files.readAllBytes(file);
            FormulaAnalysis analysis = generatorAssisted
                    ? SparCodec.analyzeFormulaOracle(original, 0)
                    : SparCodec.analyzeFormula(original, 0);
            String families = analysis.blocks().stream()
                    .map(FormulaAnalysis.BlockAnalysis::family)
                    .distinct()
                    .reduce((left, right) -> left + ", " + right)
                    .orElse("—");
            markdown.append('|').append(relative).append('|').append(original.length).append('|')
                    .append(analysis.mapId()).append('|').append(analysis.blocks().size()).append('|')
                    .append(analysis.archiveBytes()).append('|').append(analysis.parameterBytes()).append('|')
                    .append(analysis.residualBytes()).append('|').append(families).append("|\n");

            if (imageDirectory != null) {
                Path image = imageDirectory.resolve(relative.replaceAll("[^A-Za-z0-9._-]", "_") + ".png");
                FormulaPngRenderer.write(image, original, analysis, relative);
                Path parent = output.toAbsolutePath().getParent();
                String link = parent == null ? image.toString()
                        : parent.relativize(image.toAbsolutePath()).toString().replace('\\', '/');
                markdown.append("\n## ").append(relative).append("\n\n")
                        .append("![Formula atlas for ").append(relative).append("](").append(link).append(")\n");
            } else {
                markdown.append("\n## ").append(relative).append("\n");
            }
            markdown.append("\n### Выбранные блоки\n\n")
                    .append("| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |\n")
                    .append("|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|\n");
            for (FormulaAnalysis.BlockAnalysis block : analysis.blocks()) {
                markdown.append('|').append(block.index()).append('|').append(block.offset()).append('|')
                        .append(block.length()).append('|').append(block.family()).append('|')
                        .append(block.residual()).append('|').append(block.parameters()).append('|')
                        .append(block.parameterBytes()).append('|').append(block.residualBytes()).append('|')
                        .append(block.totalBytes()).append('|')
                        .append(String.format(Locale.ROOT, "%.2f", block.exactPredictionPercent())).append('|')
                        .append(String.format(Locale.ROOT, "%.2f", block.zeroCorrectionPercent())).append('|')
                        .append(block.meanRank() < 0.0 ? "—"
                                : String.format(Locale.ROOT, "%.3f", block.meanRank())).append('|')
                        .append(String.format(Locale.ROOT, "%.4f", block.residualEntropyBitsPerByte()))
                        .append("|\n");
                for (FormulaAnalysis.CandidateAnalysis candidate : block.candidates()) {
                    csv.append(csv(relative)).append(',').append(block.index()).append(',')
                            .append(block.offset()).append(',').append(block.length()).append(',')
                            .append(candidate.familyId()).append(',').append(csv(candidate.family())).append(',')
                            .append(candidate.residualKind()).append(',').append(csv(candidate.residual())).append(',')
                            .append(csv(candidate.parameters())).append(',').append(candidate.parameterBytes()).append(',')
                            .append(candidate.residualBytes()).append(',').append(candidate.totalBytes()).append(',')
                            .append(candidate.selected()).append('\n');
                }
                markdown.append("\nЛучшие альтернативы блока ").append(block.index())
                        .append(" (полный CSV содержит всех кандидатов):\n\n")
                        .append("| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |\n")
                        .append("|---|---|---|---:|---:|---:|---|\n");
                for (FormulaAnalysis.CandidateAnalysis candidate : block.candidates().stream().limit(3).toList()) {
                    markdown.append('|').append(candidate.family()).append('|').append(candidate.residual()).append('|')
                            .append(candidate.parameters()).append('|').append(candidate.parameterBytes()).append('|')
                            .append(candidate.residualBytes()).append('|').append(candidate.totalBytes()).append('|')
                            .append(candidate.selected() ? "yes" : "no").append("|\n");
                }
                markdown.append('\n');
            }
            System.out.println("Formula atlas analysed " + file);
        }

        Path absolute = output.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        Files.writeString(output, markdown.toString().stripTrailing() + "\n", StandardCharsets.UTF_8);
        String filename = output.getFileName().toString();
        int extension = filename.lastIndexOf('.');
        String base = extension < 0 ? filename : filename.substring(0, extension);
        Path candidates = output.resolveSibling(base + "-candidates.csv");
        Files.writeString(candidates, csv.toString(), StandardCharsets.UTF_8);
        System.out.println("Formula report: " + output + " (" + files.size() + " files)");
        System.out.println("Formula candidates: " + candidates);
    }

    private static String csv(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    private static void routeQuality(String[] args) throws Exception {
        requireArguments(args, 2, 3);
        Path input = Path.of(args[1]);
        byte[] original = Files.readAllBytes(input);
        List<Integer> mapIds = new ArrayList<>();
        if (args.length == 3 && !"all".equalsIgnoreCase(args[2])) {
            mapIds.add(parseMapId(args[2]));
        } else {
            for (int mapId = 0; mapId < SparCodec.SPHERE_MAP_COUNT; mapId++) {
                mapIds.add(mapId);
            }
        }

        int rawDeflateBytes = DeflateCodec.compress(original).length;
        System.out.printf(Locale.ROOT,
                "%nRoute quality: %s (%d bytes); raw Deflate: %d bytes (%.4f bits/byte)%n",
                input, original.length, rawDeflateBytes, bitsPerByte(rawDeflateBytes, original.length));
        System.out.println("H0 is marginal entropy; H1 is conditioned on the current byte. Byte sizes exclude the SPAR header.");
        System.out.printf("%4s %12s %12s %10s %10s %10s %10s %9s %9s %9s %6s %6s %6s %8s %8s %8s%n",
                "map", "route-B", "deflate-B", "H0(source)", "H0(rank)", "H1(source)", "H1(rank)",
                "LEB128", "Deflate", "mean", "p50", "p95", "p99", "rank=0%", "<=7%", ">=128%");
        for (int mapId : mapIds) {
            RouteMetrics metrics = SphereRouteTransform.measure(original, mapId);
            System.out.printf(Locale.ROOT,
                    "%4d %12d %12d %10.4f %10.4f %10.4f %10.4f %9.4f %9.4f %9.3f %6d %6d %6d %8.3f %8.3f %8.3f%n",
                    mapId, metrics.routeBytes(), metrics.routeDeflateBytes(),
                    metrics.sourceEntropyBitsPerByte(), metrics.rankEntropyBitsPerByte(),
                    metrics.sourceConditionalEntropyBitsPerByte(), metrics.rankConditionalEntropyBitsPerByte(),
                    metrics.leb128BitsPerByte(), metrics.deflateBitsPerByte(), metrics.meanRank(),
                    metrics.percentile(0.50), metrics.percentile(0.95), metrics.percentile(0.99),
                    metrics.ranksAtMostPercent(0), metrics.ranksAtMostPercent(7),
                    100.0 - metrics.ranksAtMostPercent(127));
        }
    }

    private static void writeRouteReport(Path corpus, Path output) throws Exception {
        List<Path> files = corpusFiles(corpus);
        List<FileRouteQuality> filesQuality = new ArrayList<>();
        for (Path file : files) {
            byte[] original = Files.readAllBytes(file);
            filesQuality.add(new FileRouteQuality(
                    corpus.relativize(file).toString().replace('\\', '/'),
                    original.length,
                    DeflateCodec.compress(original).length,
                    measureRoutes(original)));
            System.out.println("Measured route quality " + file);
        }

        StringBuilder markdown = new StringBuilder();
        markdown.append("# Отчёт SferaPi о качестве сферического маршрута\n\n");
        markdown.append("Сформирован: ").append(Instant.now()).append("\n\n");
        markdown.append("Файлов: **").append(filesQuality.size()).append("**; карт на файл: **")
                .append(SparCodec.SPHERE_MAP_COUNT).append("**. Измеряется точный маршрут, используемый SPAR v1; ")
                .append("28-байтовый заголовок SPAR не включён в размеры route и Deflate.\n\n");
        markdown.append("- Java: `").append(System.getProperty("java.version")).append("`\n");
        markdown.append("- OS: `").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.arch")).append("`\n\n");

        markdown.append("## Методика\n\n")
                .append("- **H0(source)** и **H0(rank)** — нулевой порядок энтропии `-Σ p·log₂(p)`, пересчитанный в биты на исходный байт. ")
                .append("Это оценки гистограмм, а не размер реального архива.\n")
                .append("- **H1(source)** и **H1(rank)** — эмпирическая условная энтропия при известном текущем байте/вершине. ")
                .append("Первый байт имеет отдельный начальный контекст; все значения пересчитаны на исходный байт.\n")
                .append("- **LEB128** — точная стоимость unsigned LEB128 до Deflate, также в битах на исходный байт.\n")
                .append("- **Deflate** — точный размер сжатого маршрута в битах на исходный байт. Raw Deflate — тот же кодек непосредственно над исходником.\n")
                .append("- **P50/P95/P99** — nearest-rank перцентили рангов. Первый байт входит в статистику: он кодируется непосредственно как ранг 0…255.\n")
                .append("- Диапазоны рангов показывают долю переходов; ранги 128…255 требуют двух байтов LEB128, остальные — одного.\n\n");

        markdown.append("## Сводка: лучшая карта по фактическому Deflate\n\n");
        markdown.append("| Файл | Исходник | Raw Deflate | Карта | Route Deflate | Δ против Raw | H0(source) | H0(rank) | H1(source) | H1(rank) | LEB128 | Deflate |\n");
        markdown.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (FileRouteQuality file : filesQuality) {
            RouteMetrics best = bestRoute(file.maps());
            markdown.append('|').append(file.file()).append('|')
                    .append(file.originalSize()).append('|').append(file.rawDeflateBytes()).append('|')
                    .append(best.mapId()).append('|').append(best.routeDeflateBytes()).append('|')
                    .append(String.format(Locale.ROOT, "%+d", best.routeDeflateBytes() - file.rawDeflateBytes())).append('|')
                    .append(format(best.sourceEntropyBitsPerByte())).append('|')
                    .append(format(best.rankEntropyBitsPerByte())).append('|')
                    .append(format(best.sourceConditionalEntropyBitsPerByte())).append('|')
                    .append(format(best.rankConditionalEntropyBitsPerByte())).append('|')
                    .append(format(best.leb128BitsPerByte())).append('|')
                    .append(format(best.deflateBitsPerByte())).append("|\n");
        }

        markdown.append("\n## Подробные метрики и распределение рангов\n");
        for (FileRouteQuality file : filesQuality) {
            markdown.append("\n### ").append(file.file()).append("\n\n");
            markdown.append("Исходник: ").append(file.originalSize()).append(" байт; Raw Deflate: ")
                    .append(file.rawDeflateBytes()).append(" байт.\n\n");
            markdown.append("| Карта | Средний ранг | H1(rank) | P50 | P95 | P99 | rank=0, % | 1–7, % | 8–31, % | 32–127, % | 128–255, % | LEB128 | Deflate |\n");
            markdown.append("|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|\n");
            for (RouteMetrics metrics : file.maps()) {
                markdown.append('|').append(metrics.mapId()).append('|')
                        .append(String.format(Locale.ROOT, "%.3f", metrics.meanRank())).append('|')
                        .append(format(metrics.rankConditionalEntropyBitsPerByte())).append('|')
                        .append(metrics.percentile(0.50)).append('|')
                        .append(metrics.percentile(0.95)).append('|')
                        .append(metrics.percentile(0.99)).append('|')
                        .append(format(metrics.ranksAtMostPercent(0))).append('|')
                        .append(format(rankBandPercent(metrics, 1, 7))).append('|')
                        .append(format(rankBandPercent(metrics, 8, 31))).append('|')
                        .append(format(rankBandPercent(metrics, 32, 127))).append('|')
                        .append(format(rankBandPercent(metrics, 128, 255))).append('|')
                        .append(format(metrics.leb128BitsPerByte())).append('|')
                        .append(format(metrics.deflateBitsPerByte())).append("|\n");
            }
        }

        markdown.append("\n## Границы интерпретации\n\n")
                .append("Снижение H0(rank) или H1(rank) относительно H(source) показывает изменение распределения, но не гарантирует выигрыш после кодирования. ")
                .append("Deflate дополнительно использует повторяющиеся последовательности, поэтому его размер не обязан совпадать с энтропией гистограммы. ")
                .append("H1 вычислен на том же потоке и не учитывает цену адаптации кодера; фактический Sphere Context проверяется отдельно. ")
                .append("Сравнение карт выполнено на всём корпусе без обучения; выбор лучшей карты по каждому файлу является диагностикой, а не честной оценкой обобщения обученной модели.\n");

        Path absolute = output.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        Files.writeString(output, markdown.toString(), StandardCharsets.UTF_8);
        System.out.println("Route quality report: " + output + " (" + filesQuality.size() + " files)");
    }

    private static List<RouteMetrics> measureRoutes(byte[] original) {
        List<RouteMetrics> metrics = new ArrayList<>();
        for (int mapId = 0; mapId < SparCodec.SPHERE_MAP_COUNT; mapId++) {
            metrics.add(SphereRouteTransform.measure(original, mapId));
        }
        return List.copyOf(metrics);
    }

    private static RouteMetrics bestRoute(List<RouteMetrics> metrics) {
        return metrics.stream()
                .min(Comparator.comparingInt(RouteMetrics::routeDeflateBytes)
                        .thenComparingInt(RouteMetrics::mapId))
                .orElseThrow();
    }

    private static double rankBandPercent(RouteMetrics metrics, int minimum, int maximum) {
        if (metrics.inputBytes() == 0) {
            return 0.0;
        }
        long below = minimum == 0 ? 0 : metrics.ranksAtMost(minimum - 1);
        return 100.0 * (metrics.ranksAtMost(maximum) - below) / metrics.inputBytes();
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    private static double bitsPerByte(long bytes, int originalSize) {
        return originalSize == 0 ? 0.0 : bytes * 8.0 / originalSize;
    }

    private static List<Path> corpusFiles(Path corpus) throws Exception {
        List<Path> files;
        try (Stream<Path> paths = Files.walk(corpus)) {
            files = paths.filter(Files::isRegularFile)
                    .filter(path -> !path.getFileName().toString().equals("manifest.csv"))
                    .filter(path -> !path.getFileName().toString().equals("README.md"))
                    .sorted()
                    .toList();
        }
        if (files.isEmpty()) {
            throw new IllegalArgumentException("No benchmark files found in " + corpus);
        }
        return files;
    }

    private static Measurement measurement(FileBenchmark benchmark, String name) {
        return benchmark.measurements().stream()
                .filter(candidate -> candidate.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing measurement " + name));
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
        System.out.println("SferaPi 0.8.0 — SPAR research codec");
        System.out.println("Usage:");
        System.out.println("  compress <input> <output.spar> [auto|raw|deflate|sphere|sphere-context|sphere-match|sphere-match-adaptive|sphere-formula|sphere-formula-oracle|pi-recursive|long-coordinate|pi-tor-window] [--image sphere.png] [--steps N]");
        System.out.println("  pi-recursive options: --chunk-size N --search-limit N --max-depth N --sectors N");
        System.out.println("  pi-recursive-info <archive.spar>");
        System.out.println("  long-coordinate-info <archive.spar>");
        System.out.println("  pi-tor-window options: --anchor-exponent N --radius N (defaults: 50 and 10; real BBP bound 4096)");
        System.out.println("  pi-tor-window-info <archive.spar>");
        System.out.println("  decompress <input.spar> <output>");
        System.out.println("  visualize <input|archive.spar> <sphere.png> [mapId] [steps]");
        System.out.println("  bench <input> [more inputs...]");
        System.out.println("  report <benchmark-data-directory> <report.md>");
        System.out.println("  route-quality <input> [mapId|all]");
        System.out.println("  route-report <benchmark-data-directory> <route-report.md>");
        System.out.println("  cost <file>");
        System.out.println("  cost-report <corpusDir> <report.md>");
        System.out.println("  formula-report <corpusDir> <report.md> [imageDir]");
        System.out.println("  formula-oracle-report <corpusDir> <report.md> [imageDir]");
        System.out.println("  formula-visualize <input|formula.spar> <atlas.png> [mapId]");
        System.out.println("  formula-oracle-visualize <input|formula.spar> <atlas.png> [mapId]");
        System.out.println("Optional: set SFERAPI_7ZIP to the 7z/7zz executable.");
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

    private record FileBenchmark(String file, int originalSize, List<Measurement> measurements) {
    }

    private record FileRouteQuality(
            String file,
            int originalSize,
            int rawDeflateBytes,
            List<RouteMetrics> maps
    ) {
    }
}
