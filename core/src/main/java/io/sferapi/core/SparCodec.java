package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.zip.CRC32C;

/** SPAR version 1 container and codec selection. */
public final class SparCodec {
    public static final int HEADER_SIZE = 28;
    public static final int SPHERE_MAP_COUNT = SphereRouteTransform.MAP_COUNT;
    private static final int MAGIC = 0x53504152; // SPAR
    private static final int VERSION = 1;

    public enum Mode {
        AUTO,
        RAW,
        DEFLATE,
        SPHERE,
        SPHERE_CONTEXT,
        SPHERE_MATCH,
        SPHERE_MATCH_ADAPTIVE,
        SPHERE_FORMULA,
        SPHERE_FORMULA_ORACLE,
        PI_RECURSIVE,
        LONG_COORDINATE,
        PI_TOR_WINDOW;

        public static Mode parse(String value) {
            return valueOf(value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
        }
    }

    private record Candidate(Codec codec, int mapId, byte[] payload) {
    }

    private SparCodec() {
    }

    public static byte[] compress(byte[] input) {
        return compress(input, Mode.AUTO);
    }

    public static CostBreakdown analyzeAdaptive(byte[] input) {
        return SphereContextCodec.analyzeAdaptive(input, 0);
    }

    /** Returns diagnostics for the exact formula payload produced by the same map. */
    public static FormulaAnalysis analyzeFormula(byte[] input, int mapId) throws IOException {
        return SphereFormulaCodec.analyze(input, mapId);
    }

    /** Diagnostics for the explicitly separated known-generator proof-of-concept. */
    public static FormulaAnalysis analyzeFormulaOracle(byte[] input, int mapId) throws IOException {
        return SphereFormulaCodec.analyze(input, mapId, true);
    }

    /** Explicit bounded recursive pi-index compression; never tried by AUTO. */
    public static byte[] compressPiRecursive(byte[] input, PiRecursiveOptions options) {
        return archive(input, new Candidate(Codec.PI_RECURSIVE, 0, PiRecursiveCodec.compress(input, options)));
    }

    /** Reads the ordered chunk manifest without performing inverse-BBP search. */
    public static PiRecursiveAnalysis analyzePiRecursive(byte[] archive) throws IOException {
        ArchiveInfo info = inspect(archive);
        if (info.codec() != Codec.PI_RECURSIVE) {
            throw new IOException("Not a pi-recursive archive");
        }
        byte[] payload = Arrays.copyOfRange(archive, HEADER_SIZE, archive.length);
        return PiRecursiveCodec.analyze(payload, Math.toIntExact(info.originalSize()));
    }

    /** One raw value up to 1 MiB, always encoded as 62-bit spiral coordinates. */
    public static byte[] compressLongCoordinate(byte[] input) {
        return archive(input, new Candidate(Codec.LONG_COORDINATE, 0, LongCoordinateCodec.compress(input)));
    }

    public static LongCoordinateAnalysis analyzeLongCoordinate(byte[] archive) throws IOException {
        ArchiveInfo info = inspect(archive);
        if (info.codec() != Codec.LONG_COORDINATE) {
            throw new IOException("Not a long-coordinate archive");
        }
        byte[] payload = Arrays.copyOfRange(archive, HEADER_SIZE, archive.length);
        return LongCoordinateCodec.analyze(payload, Math.toIntExact(info.originalSize()));
    }

    /** Explicit power-window inverse-BBP experiment backed by Apfloat; never tried by AUTO. */
    public static byte[] compressPiTorWindow(byte[] input, PiTorWindowOptions options) {
        return archive(input, new Candidate(Codec.PI_TOR_WINDOW, 0,
                PiTorWindowCodec.compress(input, options)));
    }

    public static PiTorWindowAnalysis analyzePiTorWindow(byte[] archive) throws IOException {
        ArchiveInfo info = inspect(archive);
        if (info.codec() != Codec.PI_TOR_WINDOW) {
            throw new IOException("Not a pi-tor-window archive");
        }
        byte[] payload = Arrays.copyOfRange(archive, HEADER_SIZE, archive.length);
        return PiTorWindowCodec.analyze(payload, Math.toIntExact(info.originalSize()));
    }

    /** Maps tried by AUTO; the four pi maps differ little because adaptive MTF smooths them. */
    private static final int AUTO_MAP_COUNT = 1;

    public static byte[] compress(byte[] input, Mode mode) {
        if (mode == Mode.RAW) {
            return archive(input, new Candidate(Codec.RAW, 0, input));
        }
        if (mode == Mode.DEFLATE) {
            return archive(input, new Candidate(Codec.DEFLATE, 0, DeflateCodec.compress(input)));
        }
        if (mode == Mode.PI_RECURSIVE) {
            return compressPiRecursive(input, PiRecursiveOptions.defaults());
        }
        if (mode == Mode.LONG_COORDINATE) {
            return compressLongCoordinate(input);
        }
        if (mode == Mode.PI_TOR_WINDOW) {
            return compressPiTorWindow(input, PiTorWindowOptions.defaults());
        }

        boolean auto = mode == Mode.AUTO;
        Candidate best = auto ? new Candidate(Codec.RAW, 0, input) : null;
        if (auto) {
            best = smaller(best, new Candidate(Codec.DEFLATE, 0, DeflateCodec.compress(input)));
        }
        if (auto || mode == Mode.SPHERE || mode == Mode.SPHERE_CONTEXT || mode == Mode.SPHERE_MATCH) {
            int maps = auto ? AUTO_MAP_COUNT : SPHERE_MAP_COUNT;
            boolean generatorAssisted = mode == Mode.SPHERE_FORMULA_ORACLE;
            for (int mapId = 0; mapId < maps; mapId++) {
                if (auto || mode == Mode.SPHERE) {
                    byte[] route = SphereRouteTransform.encode(input, mapId);
                    Candidate sphere = new Candidate(Codec.SPHERE, mapId, DeflateCodec.compress(route));
                    best = smaller(best, sphere);
                }
                if (auto || mode == Mode.SPHERE_CONTEXT) {
                    byte[] encoded = SphereContextCodec.compress(input, mapId);
                    Candidate context = new Candidate(Codec.SPHERE_CONTEXT, mapId, encoded);
                    best = smaller(best, context);
                }
                if (mode == Mode.SPHERE_MATCH) {
                    byte[] encoded = SphereContextCodec.compressMatches(input, mapId);
                    Candidate match = new Candidate(Codec.SPHERE_MATCH, mapId, encoded);
                    best = smaller(best, match);
                }
            }
        }
        if (auto || mode == Mode.SPHERE_MATCH_ADAPTIVE) {
            byte[] encoded = SphereContextCodec.compressMatchesAdaptive(input, 0);
            Candidate adaptive = new Candidate(Codec.SPHERE_MATCH_ADAPTIVE, 0, encoded);
            best = smaller(best, adaptive);
        }
        if (auto || mode == Mode.SPHERE_FORMULA || mode == Mode.SPHERE_FORMULA_ORACLE) {
            int maps = auto ? AUTO_MAP_COUNT : SPHERE_MAP_COUNT;
            boolean generatorAssisted = mode == Mode.SPHERE_FORMULA_ORACLE;
            for (int mapId = 0; mapId < maps; mapId++) {
                byte[] encoded = SphereFormulaCodec.compress(input, mapId, generatorAssisted);
                best = smaller(best, new Candidate(Codec.SPHERE_FORMULA, mapId, encoded));
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Unsupported compression mode: " + mode);
        }
        return archive(input, best);
    }

    public static byte[] decompress(byte[] archive) throws IOException {
        try {
            return decompressChecked(archive);
        } catch (RuntimeException exception) {
            throw new IOException("Corrupt SPAR payload: " + exception.getMessage(), exception);
        }
    }

    private static byte[] decompressChecked(byte[] archive) throws IOException {
        ArchiveInfo info = inspect(archive);
        int originalSize = Math.toIntExact(info.originalSize());
        byte[] payload = Arrays.copyOfRange(archive, HEADER_SIZE, archive.length);
        byte[] restored;

        switch (info.codec()) {
            case RAW -> {
                if (payload.length != originalSize) {
                    throw new IOException("Raw payload size does not match the header");
                }
                restored = payload;
            }
            case DEFLATE -> {
                restored = DeflateCodec.decompress(payload, originalSize);
                if (restored.length != originalSize) {
                    throw new IOException("Inflated size does not match the header");
                }
            }
            case SPHERE -> {
                int maximumRouteSize = originalSize > (Integer.MAX_VALUE - 16) / 2
                        ? Integer.MAX_VALUE
                        : originalSize * 2 + 16;
                byte[] route = DeflateCodec.decompress(payload, maximumRouteSize);
                restored = SphereRouteTransform.decode(route, info.mapId(), originalSize);
            }
            case SPHERE_CONTEXT -> {
                restored = SphereContextCodec.decompress(payload, info.mapId(), originalSize);
            }
            case SPHERE_MATCH -> {
                restored = SphereContextCodec.decompressMatches(payload, info.mapId(), originalSize);
            }
            case SPHERE_MATCH_ADAPTIVE -> {
                restored = SphereContextCodec.decompressMatchesAdaptive(payload, info.mapId(), originalSize);
            }
            case SPHERE_FORMULA -> {
                restored = SphereFormulaCodec.decompress(payload, info.mapId(), originalSize);
            }
            case PI_RECURSIVE -> {
                restored = PiRecursiveCodec.decompress(payload, originalSize);
            }
            case LONG_COORDINATE -> {
                restored = LongCoordinateCodec.decompress(payload, originalSize);
            }
            case PI_TOR_WINDOW -> {
                restored = PiTorWindowCodec.decompress(payload, originalSize);
            }
            default -> throw new IOException("Unsupported codec");
        }

        CRC32C crc = new CRC32C();
        crc.update(restored);
        if (crc.getValue() != info.crc32c()) {
            throw new IOException("CRC32C mismatch: restored data differs from the original");
        }
        return restored;
    }

    public static ArchiveInfo inspect(byte[] archive) throws IOException {
        if (archive.length < HEADER_SIZE) {
            throw new IOException("SPAR header is truncated");
        }

        DataInputStream input = new DataInputStream(new ByteArrayInputStream(archive));
        if (input.readInt() != MAGIC) {
            throw new IOException("Not a SPAR archive");
        }
        int version = input.readUnsignedByte();
        if (version != VERSION) {
            throw new IOException("Unsupported SPAR version: " + version);
        }

        Codec codec;
        try {
            codec = Codec.fromId(input.readUnsignedByte());
        } catch (IllegalArgumentException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
        int flags = input.readUnsignedByte();
        if (flags != 0) {
            throw new IOException("Unsupported SPAR flags: " + flags);
        }
        int mapId = input.readUnsignedByte();
        long originalSize = input.readLong();
        long storedSize = input.readLong();
        long crc32c = Integer.toUnsignedLong(input.readInt());

        if (originalSize < 0 || originalSize > Integer.MAX_VALUE) {
            throw new IOException("Unsupported original size: " + originalSize);
        }
        if (storedSize < 0 || storedSize != archive.length - HEADER_SIZE) {
            throw new IOException("Stored payload size does not match the archive length");
        }
        return new ArchiveInfo(codec, mapId, originalSize, storedSize, crc32c);
    }

    private static Candidate smaller(Candidate current, Candidate alternative) {
        return current == null || alternative.payload().length < current.payload().length
                ? alternative
                : current;
    }

    private static byte[] archive(byte[] original, Candidate candidate) {
        CRC32C crc = new CRC32C();
        crc.update(original);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(HEADER_SIZE + candidate.payload().length);
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeInt(MAGIC);
            output.writeByte(VERSION);
            output.writeByte(candidate.codec().id());
            output.writeByte(0);
            output.writeByte(candidate.mapId());
            output.writeLong(original.length);
            output.writeLong(candidate.payload().length);
            output.writeInt((int) crc.getValue());
            output.write(candidate.payload());
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory SPAR write failed", exception);
        }
    }
}