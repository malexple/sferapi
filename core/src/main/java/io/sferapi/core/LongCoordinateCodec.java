package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** One raw value up to 1 MiB, always represented as packed 62-bit coordinates. */
final class LongCoordinateCodec {
    static final int COORDINATE_BITS = 62;
    static final long SPIRAL_CAPACITY = 1L << COORDINATE_BITS;
    static final int MAX_INPUT_BYTES = 1_048_576;
    private static final int MAGIC = 0x4c435231; // LCR1
    private static final int PACKED = 0;
    private static final int DEFLATE_PACKED = 1;
    private static final int ALIGNED = 2;
    private static final int DEFLATE_ALIGNED = 3;

    private LongCoordinateCodec() {
    }

    static byte[] compress(byte[] input) {
        if (input.length > MAX_INPUT_BYTES) {
            throw new IllegalArgumentException("Long-coordinate experiment accepts at most 1 MiB");
        }
        EncodedCoordinates coordinates = encodeCoordinates(input);
        byte[] aligned = alignedNumericBytes(input);
        byte[] stored = coordinates.packed();
        int method = PACKED;
        byte[] candidate = DeflateCodec.compress(coordinates.packed());
        if (candidate.length < stored.length) {
            stored = candidate;
            method = DEFLATE_PACKED;
        }
        if (aligned.length < stored.length) {
            stored = aligned;
            method = ALIGNED;
        }
        candidate = DeflateCodec.compress(aligned);
        if (candidate.length < stored.length) {
            stored = candidate;
            method = DEFLATE_ALIGNED;
        }
        int storedPackedBytes = method == PACKED || method == DEFLATE_PACKED
                ? coordinates.packed().length : aligned.length;
        return writePayload(input.length, coordinates.numericBits(), coordinates.values().length,
                storedPackedBytes, method, stored);
    }

    static byte[] compressPackedForTest(byte[] input, boolean deflate) {
        EncodedCoordinates coordinates = encodeCoordinates(input);
        byte[] stored = deflate ? DeflateCodec.compress(coordinates.packed()) : coordinates.packed();
        return writePayload(input.length, coordinates.numericBits(), coordinates.values().length,
                coordinates.packed().length, deflate ? DEFLATE_PACKED : PACKED, stored);
    }

    private static byte[] writePayload(
            int originalBytes,
            int numericBits,
            int coordinateCount,
            int packedBytes,
            int method,
            byte[] stored
    ) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeInt(MAGIC);
            writeVarInt(output, originalBytes);
            writeVarInt(output, numericBits);
            writeVarInt(output, coordinateCount);
            writeVarInt(output, packedBytes);
            output.writeByte(method);
            output.write(stored);
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory long-coordinate write failed", exception);
        }
    }

    static byte[] decompress(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        Header header = readHeader(input, originalSize);
        byte[] stored = input.readNBytes(header.storedBytes());
        if (stored.length != header.storedBytes() || input.available() != 0) {
            throw new IOException("Truncated long-coordinate payload");
        }
        byte[] packed = header.method() == DEFLATE_PACKED || header.method() == DEFLATE_ALIGNED
                ? DeflateCodec.decompress(stored, header.packedBytes())
                : stored;
        if (packed.length != header.packedBytes()) {
            throw new IOException("Long-coordinate packed length mismatch");
        }
        long[] coordinates;
        if (header.numericBits() == 0) {
            coordinates = new long[] {0};
        } else if (header.method() == PACKED || header.method() == DEFLATE_PACKED) {
            coordinates = new long[header.coordinateCount()];
            BitReader reader = new BitReader(packed, 0, 0);
            for (int index = 0; index < coordinates.length; index++) {
                coordinates[index] = reader.read(COORDINATE_BITS);
            }
            reader.verifyEnd();
        } else {
            coordinates = readAlignedCoordinates(packed, header.numericBits(), header.coordinateCount());
        }
        return decodeValue(coordinates, header.originalBytes(), header.numericBits());
    }

    static LongCoordinateAnalysis analyze(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        Header header = readHeader(input, originalSize);
        if (input.available() != header.storedBytes()) {
            throw new IOException("Long-coordinate stored size mismatch");
        }
        input.skipNBytes(header.storedBytes());
        return new LongCoordinateAnalysis(header.originalBytes(), header.numericBits(),
                header.coordinateCount(), header.packedBytes(), header.storedBytes(), header.method());
    }

    private static Header readHeader(DataInputStream input, int originalSize) throws IOException {
        if (input.readInt() != MAGIC) {
            throw new IOException("Invalid long-coordinate magic");
        }
        int originalBytes = readVarInt(input);
        int numericBits = readVarInt(input);
        int coordinateCount = readVarInt(input);
        int packedBytes = readVarInt(input);
        int method = input.readUnsignedByte();
        if (originalBytes != originalSize || originalBytes > MAX_INPUT_BYTES
                || numericBits > originalBytes * 8L || coordinateCount <= 0
                || coordinateCount > (MAX_INPUT_BYTES * 8 + COORDINATE_BITS - 1) / COORDINATE_BITS
                || method < PACKED || method > DEFLATE_ALIGNED) {
            throw new IOException("Invalid long-coordinate header");
        }
        int expectedCount = numericBits == 0 ? 1 : (numericBits + COORDINATE_BITS - 1) / COORDINATE_BITS;
        if (coordinateCount != expectedCount) {
            throw new IOException("Invalid long-coordinate scale directory");
        }
        long expectedPacked = method == PACKED || method == DEFLATE_PACKED
                ? ((long) coordinateCount * COORDINATE_BITS + 7) / 8
                : (numericBits + 7L) / 8;
        if (packedBytes != expectedPacked || packedBytes > MAX_INPUT_BYTES + 16) {
            throw new IOException("Invalid long-coordinate packed size");
        }
        return new Header(originalBytes, numericBits, coordinateCount, packedBytes,
                input.available(), method);
    }

    private record Header(
            int originalBytes,
            int numericBits,
            int coordinateCount,
            int packedBytes,
            int storedBytes,
            int method
    ) {
    }

    private record EncodedCoordinates(int numericBits, long[] values, byte[] packed) {
    }

    private static long[] readAlignedCoordinates(byte[] packed, int numericBits, int count) throws IOException {
        if (packed.length == 0) {
            throw new IOException("Missing byte-aligned coordinates");
        }
        int topBits = numericBits - (count - 1) * COORDINATE_BITS;
        int firstBits = 32 - Integer.numberOfLeadingZeros(Byte.toUnsignedInt(packed[0]));
        if (firstBits == 0) {
            throw new IOException("Non-canonical byte-aligned coordinates");
        }
        BitReader reader = new BitReader(packed, 0, 8 - firstBits);
        long[] coordinates = new long[count];
        coordinates[0] = reader.read(topBits);
        for (int index = 1; index < count; index++) {
            coordinates[index] = reader.read(COORDINATE_BITS);
        }
        reader.verifyEnd();
        return coordinates;
    }

    private static byte[] alignedNumericBytes(byte[] input) {
        int first = 0;
        while (first < input.length && input[first] == 0) {
            first++;
        }
        byte[] result = new byte[input.length - first];
        System.arraycopy(input, first, result, 0, result.length);
        return result;
    }

    private static EncodedCoordinates encodeCoordinates(byte[] input) {
        int first = 0;
        while (first < input.length && input[first] == 0) {
            first++;
        }
        if (first == input.length) {
            long[] zero = new long[] {0};
            return new EncodedCoordinates(0, zero, packCoordinates(zero));
        }
        int firstValue = Byte.toUnsignedInt(input[first]);
        int firstBits = 32 - Integer.numberOfLeadingZeros(firstValue);
        int numericBits = (input.length - first - 1) * 8 + firstBits;
        int count = (numericBits + COORDINATE_BITS - 1) / COORDINATE_BITS;
        int topBits = numericBits - (count - 1) * COORDINATE_BITS;
        long[] coordinates = new long[count];
        BitReader reader = new BitReader(input, first, 8 - firstBits);
        try {
            coordinates[0] = reader.read(topBits);
            for (int index = 1; index < count; index++) {
                coordinates[index] = reader.read(COORDINATE_BITS);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory coordinate read failed", exception);
        }
        if (reader.remainingBytes() != 0) {
            throw new IllegalStateException("Coordinate conversion did not consume the exact input");
        }
        return new EncodedCoordinates(numericBits, coordinates, packCoordinates(coordinates));
    }

    private static byte[] packCoordinates(long[] coordinates) {
        BitWriter writer = new BitWriter();
        for (long coordinate : coordinates) {
            writer.write(coordinate, COORDINATE_BITS);
        }
        return writer.finish();
    }

    private static byte[] decodeValue(long[] coordinates, int originalBytes, int expectedBits) throws IOException {
        if (coordinates.length == 0) {
            throw new IOException("Missing long-coordinate value");
        }
        int topBits = Long.SIZE - Long.numberOfLeadingZeros(coordinates[0]);
        if (coordinates.length > 1 && topBits == 0 || topBits > COORDINATE_BITS) {
            throw new IOException("Non-canonical long-coordinate directory entry");
        }
        int numericBits = coordinates.length == 1 ? topBits
                : Math.toIntExact((long) (coordinates.length - 1) * COORDINATE_BITS + topBits);
        if (numericBits != expectedBits) {
            throw new IOException("Long-coordinate scale directory mismatch");
        }
        int expectedCount = numericBits == 0 ? 1
                : (numericBits + COORDINATE_BITS - 1) / COORDINATE_BITS;
        if (expectedCount != coordinates.length) {
            throw new IOException("Long-coordinate count mismatch");
        }
        if (numericBits == 0) {
            if (coordinates[0] != 0) {
                throw new IOException("Invalid zero long-coordinate value");
            }
            return new byte[originalBytes];
        }
        int numericBytes = (numericBits + 7) / 8;
        if (numericBytes > originalBytes) {
            throw new IOException("Long-coordinate value exceeds its original length");
        }
        BitWriter writer = new BitWriter();
        int leadingPadding = (8 - (numericBits & 7)) & 7;
        writer.write(0, leadingPadding);
        writer.write(coordinates[0], topBits);
        for (int index = 1; index < coordinates.length; index++) {
            writer.write(coordinates[index], COORDINATE_BITS);
        }
        byte[] numeric = writer.finish();
        if (numeric.length != numericBytes) {
            throw new IOException("Long-coordinate numeric length mismatch");
        }
        byte[] restored = new byte[originalBytes];
        System.arraycopy(numeric, 0, restored, originalBytes - numericBytes, numericBytes);
        return restored;
    }

    private static final class BitReader {
        private final byte[] input;
        private int byteIndex;
        private int bitIndex;

        private BitReader(byte[] input, int byteIndex, int bitIndex) {
            this.input = input;
            this.byteIndex = byteIndex;
            this.bitIndex = bitIndex;
        }

        private long read(int count) throws IOException {
            if (count < 0 || count > COORDINATE_BITS) {
                throw new IOException("Invalid long-coordinate bit count");
            }
            long value = 0;
            for (int index = 0; index < count; index++) {
                if (byteIndex >= input.length) {
                    throw new IOException("Truncated long-coordinate bitstream");
                }
                int bit = (Byte.toUnsignedInt(input[byteIndex]) >>> (7 - bitIndex)) & 1;
                value = (value << 1) | bit;
                bitIndex++;
                if (bitIndex == 8) {
                    bitIndex = 0;
                    byteIndex++;
                }
            }
            return value;
        }

        private int remainingBytes() {
            return input.length - byteIndex - (bitIndex == 0 ? 0 : 1);
        }

        private void verifyEnd() throws IOException {
            if (bitIndex != 0) {
                int padding = 8 - bitIndex;
                int mask = (1 << padding) - 1;
                if ((Byte.toUnsignedInt(input[byteIndex]) & mask) != 0) {
                    throw new IOException("Non-zero long-coordinate padding");
                }
                byteIndex++;
                bitIndex = 0;
            }
            if (byteIndex != input.length) {
                throw new IOException("Trailing long-coordinate bytes");
            }
        }
    }

    private static final class BitWriter {
        private final ByteArrayOutputStream output = new ByteArrayOutputStream();
        private int current;
        private int bits;

        private void write(long value, int count) {
            for (int index = count - 1; index >= 0; index--) {
                current = (current << 1) | (int) ((value >>> index) & 1);
                bits++;
                if (bits == 8) {
                    output.write(current);
                    current = 0;
                    bits = 0;
                }
            }
        }

        private byte[] finish() {
            if (bits != 0) {
                output.write(current << (8 - bits));
                current = 0;
                bits = 0;
            }
            return output.toByteArray();
        }
    }

    private static void writeVarInt(DataOutputStream output, int value) throws IOException {
        int remaining = value;
        while (remaining >= 0x80) {
            output.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte(remaining);
    }

    private static int readVarInt(DataInputStream input) throws IOException {
        int result = 0;
        for (int index = 0; index < 5; index++) {
            int value = input.readUnsignedByte();
            if (index == 4 && (value & 0xF0) != 0) {
                throw new IOException("Long-coordinate varint exceeds 32 bits");
            }
            result |= (value & 0x7F) << (index * 7);
            if ((value & 0x80) == 0) {
                return result;
            }
        }
        throw new IOException("Long-coordinate varint is too long");
    }
}
