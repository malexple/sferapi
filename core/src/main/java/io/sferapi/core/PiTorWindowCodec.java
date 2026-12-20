package io.sferapi.core;

import org.apfloat.Apint;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * Experimental raw-as-index codec: a power-of-two T1 coordinate plus/minus a bounded window.
 * No raw fallback exists. The decoder recovers the index by inverse BBP search in that window.
 */
final class PiTorWindowCodec {
    private static final int MAGIC = 0x50545731; // PTW1
    private static final int HASH_BYTES = 4;
    private static final int VALUE_HEX_DIGITS = 2;
    private static final Apint ZERO = new Apint(0);
    private static final Apint ONE = new Apint(1);

    private PiTorWindowCodec() {
    }

    static byte[] compress(byte[] input, PiTorWindowOptions options) {
        if (input.length == 0 || input.length > PiTorWindowOptions.MAX_INPUT_BYTES) {
            throw new IllegalArgumentException("Pi-tor-window accepts one non-empty raw value up to 1 MiB");
        }
        Apint target = new Apint(new BigInteger(1, input));
        TorScale.PowerWindow window = TorScale.powerWindow(options.anchorExponent(), options.radius());
        if (!window.contains(target)) {
            throw new IllegalArgumentException("Raw index is outside " + window.anchor()
                    + " +/-" + options.radius() + "; no raw fallback is used");
        }

        Signature targetSignature = signature(target);
        byte[] targetHash = hash(target);
        int rank = 0;
        for (Apint candidate = window.lower(); candidate.compareTo(target) < 0;
                candidate = candidate.add(ONE)) {
            if (signature(candidate).equals(targetSignature)
                    && Arrays.equals(hash(candidate), targetHash)) {
                rank++;
            }
        }
        return writePayload(input.length, options, targetSignature, targetHash, rank);
    }

    private static byte[] writePayload(
            int originalBytes,
            PiTorWindowOptions options,
            Signature signature,
            byte[] hash,
            int rank
    ) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeInt(MAGIC);
            writeVarInt(output, originalBytes);
            writeVarLong(output, options.anchorExponent());
            writeVarInt(output, options.radius());
            output.writeByte(signature.left());
            output.writeByte(signature.center());
            output.writeByte(signature.right());
            output.write(hash);
            writeVarInt(output, rank);
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory pi-tor-window write failed", exception);
        }
    }

    static byte[] decompress(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        Header header = readHeader(input, originalSize);
        if (input.available() != 0) {
            throw new IOException("Trailing pi-tor-window payload");
        }
        TorScale.PowerWindow window = TorScale.powerWindow(
                header.options().anchorExponent(), header.options().radius());
        int remaining = header.rank();
        for (Apint candidate = window.lower(); candidate.compareTo(window.upper()) <= 0;
                candidate = candidate.add(ONE)) {
            if (!signature(candidate).equals(header.signature())
                    || !Arrays.equals(hash(candidate), header.hash())) {
                continue;
            }
            if (remaining == 0) {
                return fixedLength(candidate, originalSize);
            }
            remaining--;
        }
        throw new IOException("No index in the T1 window matches the BBP triple and hash");
    }

    static PiTorWindowAnalysis analyze(byte[] payload, int originalSize) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        Header header = readHeader(input, originalSize);
        if (input.available() != 0) {
            throw new IOException("Trailing pi-tor-window payload");
        }
        TorScale.PowerWindow window = TorScale.powerWindow(
                header.options().anchorExponent(), header.options().radius());
        return new PiTorWindowAnalysis(originalSize, header.options().anchorExponent(),
                header.options().radius(), window.candidateCount(),
                hex(header.signature().left()), hex(header.signature().center()),
                hex(header.signature().right()), header.rank(), payload.length,
                PiTorWindowOptions.MAX_BBP_OFFSET);
    }

    private static Header readHeader(DataInputStream input, int originalSize) throws IOException {
        if (input.readInt() != MAGIC) {
            throw new IOException("Invalid pi-tor-window magic");
        }
        int storedOriginalSize = readVarInt(input);
        long exponent = readVarLong(input);
        int radius = readVarInt(input);
        PiTorWindowOptions options;
        try {
            options = new PiTorWindowOptions(exponent, radius);
        } catch (IllegalArgumentException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
        if (storedOriginalSize != originalSize || originalSize <= 0
                || originalSize > PiTorWindowOptions.MAX_INPUT_BYTES) {
            throw new IOException("Pi-tor-window original size mismatch");
        }
        Signature signature = new Signature(input.readUnsignedByte(),
                input.readUnsignedByte(), input.readUnsignedByte());
        byte[] hash = input.readNBytes(HASH_BYTES);
        if (hash.length != HASH_BYTES) {
            throw new IOException("Truncated pi-tor-window hash");
        }
        int rank = readVarInt(input);
        if (rank >= windowCandidateCount(options)) {
            throw new IOException("Pi-tor-window collision rank exceeds the candidate count");
        }
        return new Header(options, signature, hash, rank);
    }

    private static int windowCandidateCount(PiTorWindowOptions options) {
        return TorScale.powerWindow(options.anchorExponent(), options.radius()).candidateCount();
    }

    private static Signature signature(Apint index) {
        if (index.compareTo(ZERO) == 0) {
            String digits = ApfloatPiHex.hexDigits(ZERO, VALUE_HEX_DIGITS * 2,
                    PiTorWindowOptions.MAX_BBP_OFFSET);
            int center = parseByte(digits, 0);
            return new Signature(center, center, parseByte(digits, VALUE_HEX_DIGITS));
        }
        String digits = ApfloatPiHex.hexDigits(index.subtract(ONE), VALUE_HEX_DIGITS * 3,
                PiTorWindowOptions.MAX_BBP_OFFSET);
        return new Signature(parseByte(digits, 0), parseByte(digits, VALUE_HEX_DIGITS),
                parseByte(digits, VALUE_HEX_DIGITS * 2));
    }

    private static int parseByte(String digits, int offset) {
        return Integer.parseInt(digits.substring(offset, offset + VALUE_HEX_DIGITS), 16);
    }

    private static String hex(int value) {
        return String.format("%02X", value);
    }

    private static byte[] hash(Apint index) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] signed = index.toBigInteger().toByteArray();
            if (signed.length > 1 && signed[0] == 0) {
                signed = Arrays.copyOfRange(signed, 1, signed.length);
            }
            digest.update(signed);
            return Arrays.copyOf(digest.digest(), HASH_BYTES);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by Java", exception);
        }
    }

    private static byte[] fixedLength(Apint value, int length) throws IOException {
        byte[] signed = value.toBigInteger().toByteArray();
        int sourceOffset = signed.length > 1 && signed[0] == 0 ? 1 : 0;
        int significant = signed.length - sourceOffset;
        if (significant > length) {
            throw new IOException("Recovered index does not fit the original raw length");
        }
        byte[] result = new byte[length];
        System.arraycopy(signed, sourceOffset, result, length - significant, significant);
        return result;
    }

    private record Signature(int left, int center, int right) {
    }

    private record Header(PiTorWindowOptions options, Signature signature, byte[] hash, int rank) {
    }

    private static void writeVarInt(DataOutputStream output, int value) throws IOException {
        if (value < 0) {
            throw new IllegalArgumentException("VarInt must be non-negative");
        }
        writeVarLong(output, Integer.toUnsignedLong(value));
    }

    private static int readVarInt(DataInputStream input) throws IOException {
        long value = readVarLong(input);
        if (value > Integer.MAX_VALUE) {
            throw new IOException("VarInt exceeds 31 bits");
        }
        return (int) value;
    }

    private static void writeVarLong(DataOutputStream output, long value) throws IOException {
        if (value < 0) {
            throw new IllegalArgumentException("VarLong must be non-negative");
        }
        long remaining = value;
        while ((remaining & ~0x7FL) != 0) {
            output.writeByte(((int) remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte((int) remaining);
    }

    private static long readVarLong(DataInputStream input) throws IOException {
        long value = 0;
        for (int index = 0; index < 9; index++) {
            int next = input.readUnsignedByte();
            value |= (long) (next & 0x7F) << (index * 7);
            if ((next & 0x80) == 0) {
                return value;
            }
        }
        throw new IOException("VarLong is too long");
    }
}
