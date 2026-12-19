package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32C;

/** Experimental bounded inverse-BBP search with hierarchical recursive coordinates. */
final class PiRecursiveCodec {
    private static final int MAGIC = 0x50524931; // PIR1
    private static final int RAW = 0;
    private static final int DIRECT = 1;
    private static final int RECURSIVE = 2;
    private static final int MAX_HASH_BYTES = 4;
    private static final int PREFIX_DIGITS = 4096;

    private PiRecursiveCodec() {
    }

    static byte[] compress(byte[] input, PiRecursiveOptions options) {
        return compressForTest(input, options, false);
    }

    static byte[] compressForTest(byte[] input, PiRecursiveOptions options, boolean forceRecursive) {
        SearchSpace search = new SearchSpace(options.searchLimit());
        Base360Coordinates coordinates = new Base360Coordinates(options.sectors());
        int chunkCount = input.length == 0 ? 0 : (input.length - 1) / options.chunkSize() + 1;
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeInt(MAGIC);
            output.writeInt(options.chunkSize());
            output.writeInt(options.searchLimit());
            output.writeByte(options.maxDepth());
            output.writeShort(options.sectors());
            writeVarInt(output, chunkCount);
            for (int index = 0; index < chunkCount; index++) {
                int offset = index * options.chunkSize();
                int length = Math.min(options.chunkSize(), input.length - offset);
                byte[] chunk = Arrays.copyOfRange(input, offset, offset + length);
                byte[] node = forceRecursive
                        ? encodeForcedRecursive(chunk, 0, options, search, coordinates)
                        : encodeNode(chunk, 0, options, search, coordinates);
                CRC32C crc = new CRC32C();
                crc.update(chunk);
                writeVarInt(output, index);
                writeVarInt(output, length);
                writeVarInt(output, node.length);
                output.writeInt((int) crc.getValue());
                output.write(node);
            }
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory recursive pi write failed", exception);
        }
    }

    static byte[] decompress(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        PiRecursiveOptions options = readHeader(input, originalSize);
        SearchSpace search = new SearchSpace(options.searchLimit());
        Base360Coordinates coordinates = new Base360Coordinates(options.sectors());
        int chunkCount = readVarInt(input);
        int expectedCount = originalSize == 0 ? 0
                : (originalSize - 1) / options.chunkSize() + 1;
        if (chunkCount != expectedCount) {
            throw new IOException("Recursive pi chunk count does not match the original size");
        }
        ByteArrayOutputStream restored = new ByteArrayOutputStream(originalSize);
        for (int expectedIndex = 0; expectedIndex < chunkCount; expectedIndex++) {
            int index = readVarInt(input);
            int length = readVarInt(input);
            int nodeLength = readVarInt(input);
            if (index != expectedIndex || length != expectedChunkLength(
                    originalSize, options.chunkSize(), expectedIndex)
                    || nodeLength <= 0 || nodeLength > input.available()) {
                throw new IOException("Invalid recursive pi chunk record");
            }
            long expectedCrc = Integer.toUnsignedLong(input.readInt());
            byte[] node = input.readNBytes(nodeLength);
            byte[] chunk = decodeNode(node, 0, options, search, coordinates);
            if (chunk.length != length) {
                throw new IOException("Recursive pi chunk length mismatch");
            }
            CRC32C crc = new CRC32C();
            crc.update(chunk);
            if (crc.getValue() != expectedCrc) {
                throw new IOException("Recursive pi chunk CRC32C mismatch");
            }
            restored.write(chunk);
        }
        if (input.available() != 0 || restored.size() != originalSize) {
            throw new IOException("Recursive pi payload does not match the original size");
        }
        return restored.toByteArray();
    }

    static PiRecursiveAnalysis analyze(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        PiRecursiveOptions options = readHeader(input, originalSize);
        int chunkCount = readVarInt(input);
        int expectedCount = originalSize == 0 ? 0
                : (originalSize - 1) / options.chunkSize() + 1;
        if (chunkCount != expectedCount) {
            throw new IOException("Recursive pi chunk count does not match the original size");
        }
        List<PiRecursiveAnalysis.Chunk> chunks = new ArrayList<>(chunkCount);
        for (int expectedIndex = 0; expectedIndex < chunkCount; expectedIndex++) {
            int index = readVarInt(input);
            int length = readVarInt(input);
            int nodeLength = readVarInt(input);
            if (index != expectedIndex || length != expectedChunkLength(
                    originalSize, options.chunkSize(), expectedIndex)
                    || nodeLength < 2 || nodeLength > input.available()) {
                throw new IOException("Invalid recursive pi chunk record");
            }
            long crc = Integer.toUnsignedLong(input.readInt());
            byte[] node = input.readNBytes(nodeLength);
            int method = Byte.toUnsignedInt(node[0]);
            int depth = Byte.toUnsignedInt(node[1]);
            if (method < RAW || method > RECURSIVE || depth > options.maxDepth()) {
                throw new IOException("Unknown recursive pi node");
            }
            chunks.add(new PiRecursiveAnalysis.Chunk(index, length, nodeLength, method, depth, crc));
        }
        if (input.available() != 0) {
            throw new IOException("Trailing recursive pi payload");
        }
        return new PiRecursiveAnalysis(options.chunkSize(), options.searchLimit(), options.maxDepth(),
                options.sectors(), chunks);
    }

    private static PiRecursiveOptions readHeader(DataInputStream input, int originalSize) throws IOException {
        if (input.readInt() != MAGIC) {
            throw new IOException("Invalid recursive pi payload magic");
        }
        int chunkSize = input.readInt();
        int searchLimit = input.readInt();
        int maxDepth = input.readUnsignedByte();
        int sectors = input.readUnsignedShort();
        try {
            PiRecursiveOptions options = new PiRecursiveOptions(chunkSize, searchLimit, maxDepth, sectors);
            int expectedCount = originalSize == 0 ? 0 : (originalSize - 1) / chunkSize + 1;
            if (originalSize > 0 && expectedCount == 0) {
                throw new IOException("Invalid recursive pi chunking");
            }
            return options;
        } catch (IllegalArgumentException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    private static byte[] encodeForcedRecursive(
            byte[] value,
            int depth,
            PiRecursiveOptions options,
            SearchSpace search,
            Base360Coordinates coordinates
    ) throws IOException {
        BigInteger numeric = new BigInteger(1, value);
        if (depth >= options.maxDepth() || numeric.compareTo(BigInteger.valueOf(options.searchLimit())) >= 0) {
            return encodeNode(value, depth, options, search, coordinates);
        }
        int index = numeric.intValue();
        byte[] child = encodeForcedRecursive(coordinates.encode(index), depth + 1,
                options, search, coordinates);
        return encodeRecursive(value.length, index, depth, child, search);
    }

    private static byte[] encodeNode(
            byte[] value,
            int depth,
            PiRecursiveOptions options,
            SearchSpace search,
            Base360Coordinates coordinates
    ) throws IOException {
        byte[] best = encodeRaw(value, depth);
        BigInteger numeric = new BigInteger(1, value);
        if (numeric.compareTo(BigInteger.valueOf(options.searchLimit())) >= 0) {
            return best;
        }
        int index = numeric.intValue();
        byte[] direct = encodeDirect(value.length, index, depth, search);
        if (direct.length < best.length) {
            best = direct;
        }
        if (depth < options.maxDepth()) {
            byte[] coordinateBytes = coordinates.encode(index);
            byte[] child = encodeNode(coordinateBytes, depth + 1, options, search, coordinates);
            byte[] recursive = encodeRecursive(value.length, index, depth, child, search);
            if (recursive.length < best.length) {
                best = recursive;
            }
        }
        return best;
    }

    private static byte[] encodeRaw(byte[] value, int depth) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        output.writeByte(RAW);
        output.writeByte(depth);
        writeVarInt(output, value.length);
        output.write(value);
        output.flush();
        return bytes.toByteArray();
    }

    private static byte[] encodeDirect(
            int valueLength,
            int index,
            int depth,
            SearchSpace search
    ) throws IOException {
        Signature signature = search.signature(index, depth);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        output.writeByte(DIRECT);
        output.writeByte(depth);
        writeVarInt(output, valueLength);
        output.writeByte(signature.hash().length);
        output.writeShort(signature.triple());
        output.write(signature.hash());
        writeVarInt(output, signature.rank());
        output.flush();
        return bytes.toByteArray();
    }

    private static byte[] encodeRecursive(
            int valueLength,
            int index,
            int depth,
            byte[] child,
            SearchSpace search
    ) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        output.writeByte(RECURSIVE);
        output.writeByte(depth);
        writeVarInt(output, valueLength);
        output.writeShort(search.triple(index));
        output.write(Arrays.copyOf(search.hash(index, depth), MAX_HASH_BYTES));
        writeVarInt(output, child.length);
        output.write(child);
        output.flush();
        return bytes.toByteArray();
    }

    private static byte[] decodeNode(
            byte[] encoded,
            int expectedDepth,
            PiRecursiveOptions options,
            SearchSpace search,
            Base360Coordinates coordinates
    ) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(encoded));
        int method = input.readUnsignedByte();
        int depth = input.readUnsignedByte();
        if (depth != expectedDepth || depth > options.maxDepth()) {
            throw new IOException("Invalid recursive pi iteration");
        }
        int valueLength = readVarInt(input);
        if (valueLength <= 0 || valueLength > PiRecursiveOptions.MAX_CHUNK_SIZE) {
            throw new IOException("Invalid recursive pi value length");
        }
        byte[] value;
        switch (method) {
            case RAW -> {
                if (valueLength > input.available()) {
                    throw new IOException("Truncated raw recursive pi value");
                }
                value = input.readNBytes(valueLength);
            }
            case DIRECT -> {
                int hashLength = input.readUnsignedByte();
                if (hashLength > MAX_HASH_BYTES) {
                    throw new IOException("Invalid recursive pi hash length");
                }
                int triple = input.readUnsignedShort();
                byte[] hash = input.readNBytes(hashLength);
                int rank = readVarInt(input);
                int index = search.recover(triple, hash, rank, depth);
                value = fixedLength(index, valueLength);
            }
            case RECURSIVE -> {
                if (depth >= options.maxDepth()) {
                    throw new IOException("Recursive pi depth exceeds the configured bound");
                }
                int expectedTriple = input.readUnsignedShort();
                byte[] expectedHash = input.readNBytes(MAX_HASH_BYTES);
                int childLength = readVarInt(input);
                if (childLength < 2 || childLength > input.available()) {
                    throw new IOException("Invalid recursive pi child length");
                }
                byte[] child = decodeNode(input.readNBytes(childLength), depth + 1,
                        options, search, coordinates);
                int index = coordinates.decode(child, options.searchLimit());
                if (search.triple(index) != expectedTriple
                        || !Arrays.equals(Arrays.copyOf(search.hash(index, depth), MAX_HASH_BYTES), expectedHash)) {
                    throw new IOException("Recursive pi parent verification failed");
                }
                value = fixedLength(index, valueLength);
            }
            default -> throw new IOException("Unknown recursive pi node method: " + method);
        }
        if (input.available() != 0 || value.length != valueLength) {
            throw new IOException("Recursive pi node size mismatch");
        }
        return value;
    }

    private static byte[] fixedLength(int index, int length) throws IOException {
        byte[] result = new byte[length];
        int remaining = index;
        int position = length - 1;
        while (remaining != 0) {
            if (position < 0) {
                throw new IOException("Recovered index exceeds its declared length");
            }
            result[position--] = (byte) remaining;
            remaining >>>= 8;
        }
        return result;
    }

    private static int expectedChunkLength(int originalSize, int chunkSize, int index) {
        int offset = index * chunkSize;
        return Math.min(chunkSize, originalSize - offset);
    }

    private record Signature(int triple, byte[] hash, int rank) {
    }

    private static final class SearchSpace {
        private final int limit;
        private final short[] triples;

        private SearchSpace(int limit) {
            this.limit = limit;
            triples = new short[limit];
            String prefix = PrefixHolder.DIGITS;
            for (int index = 0; index < limit; index++) {
                int left = index == 0 ? 0 : Character.digit(prefix.charAt(index - 1), 16);
                int center = Character.digit(prefix.charAt(index), 16);
                int right = Character.digit(prefix.charAt(index + 1), 16);
                triples[index] = (short) ((left << 8) | (center << 4) | right);
            }
        }

        private int triple(int index) {
            return Short.toUnsignedInt(triples[index]);
        }

        private Signature signature(int target, int iteration) {
            int targetTriple = triple(target);
            byte[] targetHash = hash(target, iteration);
            int[] ranks = new int[MAX_HASH_BYTES + 1];
            for (int candidate = 0; candidate < target; candidate++) {
                if (triple(candidate) != targetTriple) {
                    continue;
                }
                ranks[0]++;
                byte[] candidateHash = hash(candidate, iteration);
                for (int length = 1; length <= MAX_HASH_BYTES; length++) {
                    if (prefixEquals(candidateHash, targetHash, length)) {
                        ranks[length]++;
                    }
                }
            }
            int bestLength = 0;
            int bestCost = varIntSize(ranks[0]);
            for (int length = 1; length <= MAX_HASH_BYTES; length++) {
                int cost = length + varIntSize(ranks[length]);
                if (cost < bestCost) {
                    bestLength = length;
                    bestCost = cost;
                }
            }
            return new Signature(targetTriple,
                    Arrays.copyOf(targetHash, bestLength), ranks[bestLength]);
        }

        private int recover(int expectedTriple, byte[] expectedHash, int rank, int iteration) throws IOException {
            int remaining = rank;
            for (int candidate = 0; candidate < limit; candidate++) {
                if (triple(candidate) != expectedTriple) {
                    continue;
                }
                if (!prefixEquals(hash(candidate, iteration), expectedHash, expectedHash.length)) {
                    continue;
                }
                if (remaining == 0) {
                    return candidate;
                }
                remaining--;
            }
            throw new IOException("No recursive pi index matches the signature");
        }

        private static boolean prefixEquals(byte[] value, byte[] prefix, int length) {
            for (int index = 0; index < length; index++) {
                if (value[index] != prefix[index]) {
                    return false;
                }
            }
            return true;
        }

        private static byte[] hash(int index, int iteration) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                digest.update(unsignedIndex(index));
                digest.update((byte) iteration);
                return digest.digest();
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException("SHA-256 is required by Java", exception);
            }
        }

        private static byte[] unsignedIndex(int index) {
            if (index == 0) {
                return new byte[] {0};
            }
            if (index <= 0xFF) {
                return new byte[] {(byte) index};
            }
            return new byte[] {(byte) (index >>> 8), (byte) index};
        }
    }

    private static final class PrefixHolder {
        private static final String DIGITS = createPrefix();

        private static String createPrefix() {
            StringBuilder digits = new StringBuilder(PREFIX_DIGITS);
            for (int index = 0; index < PREFIX_DIGITS; index++) {
                digits.append(PiHex.hexDigits(index, 1));
            }
            return digits.toString();
        }
    }

    static void writeVarInt(DataOutputStream output, int value) throws IOException {
        if (value < 0) {
            throw new IllegalArgumentException("VarInt value must be non-negative");
        }
        int remaining = value;
        while (remaining >= 0x80) {
            output.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte(remaining);
    }

    static int readVarInt(DataInputStream input) throws IOException {
        int result = 0;
        for (int index = 0; index < 5; index++) {
            int value = input.readUnsignedByte();
            if (index == 4 && (value & 0xF0) != 0) {
                throw new IOException("VarInt exceeds 32 bits");
            }
            result |= (value & 0x7F) << (index * 7);
            if ((value & 0x80) == 0) {
                return result;
            }
        }
        throw new IOException("VarInt is too long");
    }

    private static int varIntSize(int value) {
        int size = 1;
        while (value >= 0x80) {
            size++;
            value >>>= 7;
        }
        return size;
    }
}
