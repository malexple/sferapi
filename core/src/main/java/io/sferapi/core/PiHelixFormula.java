package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Beam-searched pi-index paths on a two-level discrete helix, with exact index corrections. */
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
    private static final int ANCHOR_TOKENS = 8;
    private static final int MAXIMUM_SEED_PATHS = 4096;
    private static final int INITIAL_BEAM_WIDTH = 64;
    private static final int OCCURRENCE_BRANCHES = 4;
    private static final int FINALISTS = 8;
    private static final double LOG_2 = 0.6931471805599453;

    private PiHelixFormula() {
    }

    record Candidate(byte[] serialized, int[] parameters, byte[] generated, int score) {
    }

    record Restored(int[] parameters, byte[] generated) {
    }

    /** Beam search over anchor-derived paths with adaptive correction-cost pruning. */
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

        List<HelixPath> seeds = seedPaths(prefix, tokens);
        if (seeds.isEmpty()) {
            return null;
        }
        seeds.sort(Comparator.comparingDouble((HelixPath path) -> probeScore(prefix, tokens, path))
                .thenComparing(PiHelixFormula::comparePaths));
        List<BeamState> beam = new ArrayList<>(INITIAL_BEAM_WIDTH);
        for (HelixPath path : seeds.subList(0, Math.min(INITIAL_BEAM_WIDTH, seeds.size()))) {
            beam.add(new BeamState(path));
        }
        for (int token = 0; token < tokenCount; token++) {
            List<BeamBranch> branches = new ArrayList<>();
            for (BeamState state : beam) {
                state.addBranches(prefix, tokens[token], token, branches);
            }
            beam = materialize(branches, beamWidthAfter(token));
        }
        beam = prune(beam, FINALISTS);
        Candidate best = null;
        for (BeamState state : beam) {
            Candidate candidate = build(prefix, tokens, state);
            if (best == null || candidate.score() < best.score()) {
                best = candidate;
            }
        }
        return best;
    }

    private static int beamWidthAfter(int token) {
        if (token >= 1023) {
            return 4;
        }
        if (token >= 255) {
            return 8;
        }
        if (token >= 63) {
            return 16;
        }
        return token >= 15 ? 32 : INITIAL_BEAM_WIDTH;
    }

    private static List<BeamState> materialize(List<BeamBranch> branches, int width) {
        branches.sort(Comparator.comparingDouble(BeamBranch::score)
                .thenComparing(branch -> branch.parent().path, PiHelixFormula::comparePaths)
                .thenComparingInt(BeamBranch::symbol));
        List<BeamState> result = new ArrayList<>(Math.min(width, branches.size()));
        for (BeamBranch branch : branches.subList(0, Math.min(width, branches.size()))) {
            result.add(new BeamState(branch));
        }
        return result;
    }

    private static List<HelixPath> seedPaths(Prefix prefix, int[] tokens) {
        Set<HelixPath> unique = new HashSet<>();
        int anchors = Math.min(ANCHOR_TOKENS, tokens.length);
        for (int first = 0; first < anchors - 1; first++) {
            int[] left = prefix.occurrences(tokens[first]);
            if (left == null) {
                continue;
            }
            for (int second = first + 1; second < anchors; second++) {
                int[] right = prefix.occurrences(tokens[second]);
                if (right == null) {
                    continue;
                }
                int distance = second - first;
                for (int initialAnchor : left) {
                    for (int nextAnchor : right) {
                        int difference = nextAnchor - initialAnchor;
                        if (difference % distance == 0) {
                            int initial = initialAnchor - difference / distance * first;
                            if (initial >= 0 && initial < PREFIX_DIGITS) {
                                addSeed(unique, new HelixPath(FORMULA_FLAT, initial,
                                        difference / distance, 0, 0), prefix, first, initialAnchor,
                                        second, nextAnchor);
                            }
                        }
                        addIndependentSeeds(unique, initialAnchor, nextAnchor, first, second, prefix);
                    }
                }
            }
        }
        return new ArrayList<>(unique);
    }

    private static void addIndependentSeeds(Set<HelixPath> seeds, int left, int right,
                                            int first, int second, Prefix prefix) {
        int distance = second - first;
        int globalDifference = right / (LOCAL_SPIRALS * LOCAL_POSITIONS)
                - left / (LOCAL_SPIRALS * LOCAL_POSITIONS);
        if (globalDifference % distance != 0) {
            return;
        }
        int stepG = globalDifference / distance;
        for (int stepPosition = 0; stepPosition < LOCAL_POSITIONS; stepPosition++) {
            for (int stepLocal = 0; stepLocal < LOCAL_SPIRALS; stepLocal++) {
                int position = Math.floorMod(left % LOCAL_POSITIONS - stepPosition * first,
                        LOCAL_POSITIONS);
                int local = Math.floorMod((left / LOCAL_POSITIONS) % LOCAL_SPIRALS - stepLocal * first,
                        LOCAL_SPIRALS);
                int global = left / (LOCAL_SPIRALS * LOCAL_POSITIONS) - stepG * first;
                if (global < 0) {
                    continue;
                }
                int initial = (global * LOCAL_SPIRALS + local) * LOCAL_POSITIONS + position;
                if (initial < PREFIX_DIGITS) {
                    addSeed(seeds, new HelixPath(FORMULA_INDEPENDENT, initial,
                            stepPosition, stepLocal, stepG), prefix, first, left, second, right);
                }
            }
        }
    }

    private static void addSeed(Set<HelixPath> seeds, HelixPath path, Prefix prefix,
                                int first, int left, int second, int right) {
        if (seeds.size() >= MAXIMUM_SEED_PATHS || seeds.contains(path)) {
            return;
        }
        if (path(path, first) == left && path(path, second) == right) {
            seeds.add(path);
        }
    }

    private static double probeScore(Prefix prefix, int[] tokens, HelixPath path) {
        double score = 0.0;
        int probes = Math.min(tokens.length, 16);
        for (int token = 0; token < probes; token++) {
            long predicted = path(path, token);
            int[] occurrences = prefix.occurrences(tokens[token]);
            if (occurrences == null || !validIndex(predicted)) {
                score += 24.0;
                continue;
            }
            long delta = nearest(occurrences, predicted) - predicted;
            score += delta == 0 ? 0.0 : 3.0 + Math.log1p(Math.abs(delta)) / LOG_2;
        }
        return score;
    }

    private static List<BeamState> prune(List<BeamState> states, int width) {
        states.sort(Comparator.comparingDouble(BeamState::score)
                .thenComparing(state -> state.path, PiHelixFormula::comparePaths));
        return new ArrayList<>(states.subList(0, Math.min(width, states.size())));
    }

    private static int comparePaths(HelixPath left, HelixPath right) {
        int comparison = Integer.compare(left.formula(), right.formula());
        if (comparison != 0) {
            return comparison;
        }
        comparison = Integer.compare(left.initial(), right.initial());
        if (comparison != 0) {
            return comparison;
        }
        comparison = Integer.compare(left.stepA(), right.stepA());
        if (comparison != 0) {
            return comparison;
        }
        comparison = Integer.compare(left.stepB(), right.stepB());
        return comparison != 0 ? comparison : Integer.compare(left.stepG(), right.stepG());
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

    private static Candidate build(Prefix prefix, int[] tokens, BeamState state) {
        int[] symbols = new int[tokens.length];
        BeamState cursor = state;
        for (int token = tokens.length - 1; token >= 0; token--) {
            symbols[token] = cursor.symbol;
            cursor = cursor.parent;
        }
        HelixPath selected = state.path;
        ByteArrayOutputStream correctionBytes = new ByteArrayOutputStream();
        DataOutputStream correctionOutput = new DataOutputStream(correctionBytes);
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        FrequencyTable flags = new FrequencyTable(2);
        FrequencyTable values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
        byte[] generated = new byte[tokens.length * BYTES_PER_TOKEN];
        int literals = 0;
        try {
            for (int token = 0; token < tokens.length; token++) {
                long predicted = path(selected, token);
                int symbol = symbols[token];
                if (symbol == 1) {
                    literals++;
                    long safe = validIndex(predicted) ? predicted : 0;
                    int value = prefix.tokenAt((int) safe);
                    generated[token * 2] = (byte) (value >>> 8);
                    generated[token * 2 + 1] = (byte) value;
                } else {
                    long index = predicted + (symbol == 0 ? 0 : unzigzag(symbol - 2));
                    if (!validIndex(index) || prefix.tokenAt((int) index) != tokens[token]) {
                        throw new IllegalStateException("Invalid occurrence-beam history");
                    }
                    generated[token * 2] = (byte) (tokens[token] >>> 8);
                    generated[token * 2 + 1] = (byte) tokens[token];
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
        int[] parameters = {HEX_PER_TOKEN, LOCAL_SPIRALS, LOCAL_POSITIONS, selected.formula(),
                selected.initial(), selected.stepA(), selected.stepB(), selected.stepG(),
                encodedCorrections.length, literals};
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

    private static long path(HelixPath path, int token) {
        return path(path.initial(), path.formula(), path.stepA(), path.stepB(), path.stepG(), token);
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

    private static int lowerBound(int[] sorted, long target) {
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
        return low;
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

    private record HelixPath(int formula, int initial, int stepA, int stepB, int stepG) {
    }

    private record BeamBranch(BeamState parent, int symbol, double bits, int literals) {
        private double score() {
            return bits + literals * 16.0;
        }
    }

    private static final class BeamState {
        private final HelixPath path;
        private final BeamState parent;
        private final int symbol;
        private final FrequencyTable flags;
        private final FrequencyTable values;
        private final double bits;
        private final int literals;

        private BeamState(HelixPath path) {
            this.path = path;
            parent = null;
            symbol = -1;
            flags = new FrequencyTable(2);
            values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
            bits = 0.0;
            literals = 0;
        }

        private BeamState(BeamBranch branch) {
            parent = branch.parent();
            path = parent.path;
            symbol = branch.symbol();
            flags = new FrequencyTable(parent.flags);
            values = new FrequencyTable(parent.values);
            bits = branch.bits();
            literals = branch.literals();
            int nonzero = symbol == 0 ? 0 : 1;
            // Preserve family 13's established wire model: both encoder and decoder update twice.
            flags.update(nonzero);
            flags.update(nonzero);
            if (symbol != 0) {
                values.update(symbol - 1);
                values.update(symbol - 1);
            }
        }

        private void addBranches(Prefix prefix, int tokenValue, int token, List<BeamBranch> output) {
            long predicted = path(path, token);
            int[] occurrences = prefix.occurrences(tokenValue);
            List<Integer> symbols = new ArrayList<>();
            if (occurrences != null) {
                int insertion = lowerBound(occurrences, predicted);
                if (insertion < occurrences.length) {
                    addSymbol(symbols, correctionSymbol(occurrences[insertion], predicted));
                }
                if (insertion > 0) {
                    addSymbol(symbols, correctionSymbol(occurrences[insertion - 1], predicted));
                }
                addSymbol(symbols, correctionSymbol(nearest(occurrences, predicted), predicted));
                int cheapest = -1;
                double cheapestCost = Double.POSITIVE_INFINITY;
                for (int occurrence : occurrences) {
                    int candidate = correctionSymbol(occurrence, predicted);
                    if (candidate < 0) {
                        continue;
                    }
                    double cost = incrementalCost(candidate);
                    if (cost < cheapestCost) {
                        cheapestCost = cost;
                        cheapest = candidate;
                    }
                }
                if (cheapest >= 0) {
                    addSymbol(symbols, cheapest);
                }
            }
            List<BeamBranch> local = new ArrayList<>(symbols.size() + 1);
            for (int candidate : symbols) {
                local.add(branch(candidate));
            }
            local.add(branch(1));
            local.sort(Comparator.comparingDouble(BeamBranch::score).thenComparingInt(BeamBranch::symbol));
            output.addAll(local.subList(0, Math.min(OCCURRENCE_BRANCHES, local.size())));
        }

        private BeamBranch branch(int symbol) {
            return new BeamBranch(this, symbol, bits + incrementalCost(symbol),
                    literals + (symbol == 1 ? 1 : 0));
        }

        private double incrementalCost(int symbol) {
            int nonzero = symbol == 0 ? 0 : 1;
            double cost = bitCost(flags, nonzero);
            return symbol == 0 ? cost : cost + bitCost(values, symbol - 1);
        }

        private static int correctionSymbol(int occurrence, long predicted) {
            long delta = occurrence - predicted;
            if (delta < -PREFIX_DIGITS || delta > PREFIX_DIGITS) {
                return -1;
            }
            return delta == 0 ? 0 : zigzag(Math.toIntExact(delta)) + 2;
        }

        private static void addSymbol(List<Integer> symbols, int symbol) {
            if (symbol >= 0 && !symbols.contains(symbol)) {
                symbols.add(symbol);
            }
        }

        private double score() {
            return bits + literals * 16.0;
        }
    }

    private static double bitCost(FrequencyTable frequencies, int symbol) {
        return -Math.log((double) frequencies.frequency(symbol) / frequencies.total()) / LOG_2;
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

        private int tokenAt(int index) {
            int value = 0;
            for (int digit = 0; digit < HEX_PER_TOKEN; digit++) {
                value = (value << 4) | Character.digit(digits.charAt(index + digit), 16);
            }
            return value;
        }
    }
}
