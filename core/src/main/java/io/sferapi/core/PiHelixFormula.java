package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Experimental pi-index paths on a two-level discrete helix, with exact index corrections. */
final class PiHelixFormula {
    static final int PREFIX_DIGITS = 4096;
    static final int LOCAL_SPIRALS = 4;
    static final int LOCAL_POSITIONS = 4;
    private static final int HEX_PER_TOKEN = 4;
    private static final int BYTES_PER_TOKEN = HEX_PER_TOKEN / 2;
    private static final int MAXIMUM_INPUT = 16_384;
    private static final int MAXIMUM_SERIALIZED_MODEL = 65_536;
    private static final int CORRECTION_SYMBOLS = PREFIX_DIGITS * 2 + 3;
    private static final int FORMULA_FLAT = 0;
    private static final int FORMULA_INDEPENDENT = 1;

    private PiHelixFormula() {
    }

    record Candidate(byte[] serialized, int[] parameters, byte[] generated, int score) {
    }

    record Restored(int[] parameters, byte[] generated) {
    }

    /** Searches exact and corrected paths over the first two token occurrences. */
    static Candidate fit(byte[] input, int offset, int length) {
        if (offset != 0 || length != input.length || length < 16 || length > MAXIMUM_INPUT
                || (length & 1) != 0) {
            return null;
        }
        Prefix prefix = PrefixHolder.INSTANCE;
        int tokenCount = length / BYTES_PER_TOKEN;
        int[] tokens = new int[tokenCount];
        for (int index = 0; index < tokenCount; index++) {
            tokens[index] = (Byte.toUnsignedInt(input[index * 2]) << 8)
                    | Byte.toUnsignedInt(input[index * 2 + 1]);
        }
        int[] first = prefix.occurrences(tokens[0]);
        int[] second = prefix.occurrences(tokens[1]);
        if (first == null || second == null) {
            return null;
        }

        Candidate best = null;
        Set<String> visited = new HashSet<>();
        for (int initial : first) {
            for (int next : second) {
                Candidate flat = candidateForPair(prefix, tokens, initial, next, FORMULA_FLAT);
                if (flat != null && visited.add("f" + initial + ":" + (next - initial))
                        && (best == null || flat.score() < best.score())) {
                    best = flat;
                }
                Candidate independent = candidateForPair(prefix, tokens, initial, next, FORMULA_INDEPENDENT);
                if (independent != null) {
                    int[] p = independent.parameters();
                    if (visited.add("i" + initial + ":" + p[5] + ":" + p[6] + ":" + p[7])
                            && (best == null || independent.score() < best.score())) {
                        best = independent;
                    }
                }
            }
        }
        return best;
    }

    static Restored restore(byte[] serialized, int expectedSize) throws IOException {
        if (serialized.length == 0 || serialized.length > MAXIMUM_SERIALIZED_MODEL
                || expectedSize < 0 || (expectedSize & 1) != 0
                || expectedSize / BYTES_PER_TOKEN > MAXIMUM_INPUT / BYTES_PER_TOKEN) {
            throw new IOException("Invalid pi-helix model size");
        }
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(serialized));
        int hexPerToken = input.readUnsignedByte();
        int spirals = readVarInt(input);
        int positions = readVarInt(input);
        int formula = input.readUnsignedByte();
        if (hexPerToken != HEX_PER_TOKEN || spirals != LOCAL_SPIRALS || positions != LOCAL_POSITIONS
                || formula < FORMULA_FLAT || formula > FORMULA_INDEPENDENT) {
            throw new IOException("Unsupported pi-helix geometry");
        }
        int initial = readVarInt(input);
        int stepA;
        int stepB = 0;
        int stepG = 0;
        if (formula == FORMULA_FLAT) {
            stepA = readSignedVarInt(input);
        } else {
            stepA = readVarInt(input);
            stepB = readVarInt(input);
            stepG = readSignedVarInt(input);
            if (stepA >= positions || stepB >= spirals) {
                throw new IOException("Invalid pi-helix phase step");
            }
        }
        int correctionLength = readVarInt(input);
        if (correctionLength <= 0 || correctionLength > input.available()) {
            throw new IOException("Invalid pi-helix correction stream");
        }
        byte[] corrections = input.readNBytes(correctionLength);
        if (input.available() != 0) {
            throw new IOException("Trailing pi-helix model bytes");
        }

        int tokenCount = expectedSize / BYTES_PER_TOKEN;
        byte[] generated = new byte[expectedSize];
        ArithmeticDecoder decoder = new ArithmeticDecoder(corrections);
        FrequencyTable flags = new FrequencyTable(2);
        FrequencyTable values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
        for (int token = 0; token < tokenCount; token++) {
            int nonzero = decoder.decode(flags);
            flags.update(nonzero);
            int symbol = 0;
            if (nonzero != 0) {
                symbol = decoder.decode(values) + 1;
                values.update(symbol - 1);
            }
            long predicted = path(initial, formula, stepA, stepB, stepG, token);
            long index = predicted;
            if (symbol > 1) {
                index += unzigzag(symbol - 2);
            }
            if (!validIndex(index)) {
                if (symbol == 1) {
                    index = 0;
                } else {
                    throw new IOException("Pi-helix index outside the prefix");
                }
            }
            int value = tokenAt(PiHex.hexDigits(Math.toIntExact(index), HEX_PER_TOKEN));
            generated[token * 2] = (byte) (value >>> 8);
            generated[token * 2 + 1] = (byte) value;
        }
        int[] parameters = {hexPerToken, spirals, positions, formula, initial, stepA, stepB, stepG,
                correctionLength, 0};
        return new Restored(parameters, generated);
    }

    static String prefixDigitsForTest() {
        return PrefixHolder.INSTANCE.digits;
    }

    static String describe(int[] p) {
        return "prefix=" + PREFIX_DIGITS + "; helix=" + p[1] + "x" + p[2]
                + "; path=" + (p[3] == FORMULA_FLAT ? "linear" : "independent")
                + "; I0=" + p[4] + "; steps=" + p[5] + "," + p[6] + "," + p[7]
                + "; correctionBytes=" + p[8];
    }

    private static Candidate candidateForPair(Prefix prefix, int[] tokens, int initial, int next, int formula) {
        int stepA;
        int stepB = 0;
        int stepG = 0;
        if (formula == FORMULA_FLAT) {
            stepA = next - initial;
        } else {
            stepA = Math.floorMod(next % LOCAL_POSITIONS - initial % LOCAL_POSITIONS, LOCAL_POSITIONS);
            int firstLocal = (initial / LOCAL_POSITIONS) % LOCAL_SPIRALS;
            int nextLocal = (next / LOCAL_POSITIONS) % LOCAL_SPIRALS;
            stepB = Math.floorMod(nextLocal - firstLocal, LOCAL_SPIRALS);
            stepG = next / (LOCAL_SPIRALS * LOCAL_POSITIONS)
                    - initial / (LOCAL_SPIRALS * LOCAL_POSITIONS);
        }
        long third = path(initial, formula, stepA, stepB, stepG, 2);
        return validIndex(third) && prefix.matches(tokens[2], (int) third)
                ? build(prefix, tokens, initial, formula, stepA, stepB, stepG) : null;
    }

    private static Candidate build(Prefix prefix, int[] tokens, int initial, int formula,
                                   int stepA, int stepB, int stepG) {
        ByteArrayOutputStream correctionBytes = new ByteArrayOutputStream();
        DataOutputStream correctionOutput = new DataOutputStream(correctionBytes);
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        FrequencyTable flags = new FrequencyTable(2);
        FrequencyTable values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
        byte[] generated = new byte[tokens.length * BYTES_PER_TOKEN];
        int literals = 0;
        try {
            for (int token = 0; token < tokens.length; token++) {
                long predicted = path(initial, formula, stepA, stepB, stepG, token);
                int[] occurrences = prefix.occurrences(tokens[token]);
                int symbol;
                if (occurrences == null) {
                    symbol = 1;
                    literals++;
                    long safe = validIndex(predicted) ? predicted : 0;
                    int value = prefix.tokenAt((int) safe);
                    generated[token * 2] = (byte) (value >>> 8);
                    generated[token * 2 + 1] = (byte) value;
                } else {
                    int nearest = nearest(occurrences, predicted);
                    long delta = nearest - predicted;
                    if (delta >= -PREFIX_DIGITS && delta <= PREFIX_DIGITS) {
                        symbol = delta == 0 ? 0 : zigzag(Math.toIntExact(delta)) + 2;
                        generated[token * 2] = (byte) (tokens[token] >>> 8);
                        generated[token * 2 + 1] = (byte) tokens[token];
                    } else {
                        symbol = 1;
                        literals++;
                        long safe = validIndex(predicted) ? predicted : 0;
                        int value = prefix.tokenAt((int) safe);
                        generated[token * 2] = (byte) (value >>> 8);
                        generated[token * 2 + 1] = (byte) value;
                    }
                }
                encoder.encode(flags, symbol == 0 ? 0 : 1);
                flags.update(symbol == 0 ? 0 : 1);
                if (symbol != 0) {
                    encoder.encode(values, symbol - 1);
                    values.update(symbol - 1);
                }
            }
            correctionOutput.write(encoder.finish());
            correctionOutput.flush();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory pi-helix write failed", exception);
        }
        byte[] encodedCorrections = correctionBytes.toByteArray();
        int[] parameters = {HEX_PER_TOKEN, LOCAL_SPIRALS, LOCAL_POSITIONS, formula, initial,
                stepA, stepB, stepG, encodedCorrections.length, literals};
        byte[] serialized = serialize(parameters, encodedCorrections);
        return new Candidate(serialized, parameters, generated, serialized.length + literals * 3);
    }

    private static byte[] serialize(int[] p, byte[] corrections) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeByte(p[0]);
            writeVarInt(output, p[1]);
            writeVarInt(output, p[2]);
            output.writeByte(p[3]);
            writeVarInt(output, p[4]);
            if (p[3] == FORMULA_FLAT) {
                writeSignedVarInt(output, p[5]);
            } else {
                writeVarInt(output, p[5]);
                writeVarInt(output, p[6]);
                writeSignedVarInt(output, p[7]);
            }
            writeVarInt(output, corrections.length);
            output.write(corrections);
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory pi-helix serialization failed", exception);
        }
    }

    private static long path(int initial, int formula, int stepA, int stepB, int stepG, int token) {
        if (formula == FORMULA_FLAT) {
            return initial + (long) stepA * token;
        }
        int position = initial % LOCAL_POSITIONS;
        int local = (initial / LOCAL_POSITIONS) % LOCAL_SPIRALS;
        long global = initial / (LOCAL_SPIRALS * LOCAL_POSITIONS);
        position = (int) ((position + (long) stepA * token) % LOCAL_POSITIONS);
        local = (int) ((local + (long) stepB * token) % LOCAL_SPIRALS);
        global += (long) stepG * token;
        return (global * LOCAL_SPIRALS + local) * LOCAL_POSITIONS + position;
    }

    private static int nearest(int[] sorted, long target) {
        int low = 0;
        int high = sorted.length;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (sorted[middle] < target) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        if (low == 0) {
            return sorted[0];
        }
        if (low == sorted.length) {
            return sorted[sorted.length - 1];
        }
        return Math.abs(sorted[low] - target) < Math.abs(sorted[low - 1] - target)
                ? sorted[low] : sorted[low - 1];
    }

    private static boolean validIndex(long index) {
        return index >= 0 && index <= PREFIX_DIGITS - HEX_PER_TOKEN;
    }

    private static int zigzag(int value) {
        return (value << 1) ^ (value >> 31);
    }

    private static int unzigzag(int value) {
        return (value >>> 1) ^ -(value & 1);
    }

    private static int tokenAt(String digits) {
        int value = 0;
        for (int index = 0; index < digits.length(); index++) {
            value = (value << 4) | Character.digit(digits.charAt(index), 16);
        }
        return value;
    }

    private static void writeSignedVarInt(DataOutputStream output, int value) throws IOException {
        writeVarInt(output, zigzag(value));
    }

    private static int readSignedVarInt(DataInputStream input) throws IOException {
        return unzigzag(readVarInt(input));
    }

    private static void writeVarInt(DataOutputStream output, int value) throws IOException {
        if (value < 0) {
            throw new IllegalArgumentException("Negative varint");
        }
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            output.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte(remaining);
    }

    private static int readVarInt(DataInputStream input) throws IOException {
        int value = 0;
        for (int index = 0; index < 5; index++) {
            int next = input.readUnsignedByte();
            value |= (next & 0x7F) << (index * 7);
            if ((next & 0x80) == 0) {
                return value;
            }
        }
        throw new IOException("Oversized pi-helix varint");
    }

    private static final class PrefixHolder {
        private static final Prefix INSTANCE = new Prefix();
    }

    private static final class Prefix {
        private final String digits;
        private final int[][] occurrences = new int[1 << 16][];

        private Prefix() {
            StringBuilder text = new StringBuilder(PREFIX_DIGITS);
            for (int index = 0; index < PREFIX_DIGITS; index++) {
                text.append(PiHex.hexDigits(index, 1));
            }
            digits = text.toString();
            int[] counts = new int[1 << 16];
            for (int index = 0; index <= PREFIX_DIGITS - HEX_PER_TOKEN; index++) {
                counts[tokenAt(index)]++;
            }
            for (int token = 0; token < counts.length; token++) {
                if (counts[token] != 0) {
                    occurrences[token] = new int[counts[token]];
                }
            }
            Arrays.fill(counts, 0);
            for (int index = 0; index <= PREFIX_DIGITS - HEX_PER_TOKEN; index++) {
                int token = tokenAt(index);
                occurrences[token][counts[token]++] = index;
            }
        }

        private int[] occurrences(int token) {
            return occurrences[token];
        }

        private boolean matches(int token, int index) {
            return tokenAt(index) == token;
        }

        private int tokenAt(int index) {
            int value = 0;
            for (int digit = 0; digit < HEX_PER_TOKEN; digit++) {
                value = (value << 4) | Character.digit(digits.charAt(index + digit), 16);
            }
            return value;
        }
    }
}
