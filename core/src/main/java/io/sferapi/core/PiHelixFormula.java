package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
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
    private static final int VARIABLE_PATHS = 8;
    private static final int VARIABLE_OFFSET_BEAM = 4;
    private static final int VARIABLE_BRANCHES_PER_LENGTH = 3;
    private static final int VARIABLE_LENGTH_CLASSES = 2;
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

    /** Variable one/two-byte blocks with an offset-synchronous segmentation beam. */
    static Candidate fitVariable(byte[] input, int offset, int length) {
        if (offset != 0 || length != input.length || length < 16 || length > MAXIMUM_INPUT) {
            return null;
        }
        Prefix prefix = PrefixHolder.INSTANCE;
        int anchorCount = length / BYTES_PER_TOKEN;
        int[] anchors = new int[anchorCount];
        for (int index = 0; index < anchorCount; index++) {
            anchors[index] = (Byte.toUnsignedInt(input[index * 2]) << 8)
                    | Byte.toUnsignedInt(input[index * 2 + 1]);
        }
        List<HelixPath> paths = seedPaths(prefix, anchors);
        paths.sort(Comparator.comparingDouble((HelixPath path) -> probeScore(prefix, anchors, path))
                .thenComparing(PiHelixFormula::comparePaths));
        Candidate best = null;
        for (HelixPath path : paths.subList(0, Math.min(VARIABLE_PATHS, paths.size()))) {
            VariableState state = searchVariable(prefix, input, path);
            if (state != null) {
                Candidate candidate = buildVariable(prefix, input, state);
                if (best == null || candidate.score() < best.score()) {
                    best = candidate;
                }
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

    private static VariableState searchVariable(Prefix prefix, byte[] input, HelixPath path) {
        @SuppressWarnings("unchecked")
        List<VariableBranch>[] incoming = new List[input.length + 1];
        for (int index = 0; index <= input.length; index++) {
            incoming[index] = new ArrayList<>();
        }
        for (int offset = 0; offset <= input.length; offset++) {
            List<VariableState> states = new ArrayList<>(VARIABLE_OFFSET_BEAM);
            if (offset == 0) {
                states.add(new VariableState(path));
            } else {
                incoming[offset].sort(Comparator.comparingDouble(VariableBranch::score)
                        .thenComparingInt(VariableBranch::lengthClass)
                        .thenComparingInt(VariableBranch::symbol));
                for (VariableBranch branch : incoming[offset].subList(0,
                        Math.min(VARIABLE_OFFSET_BEAM, incoming[offset].size()))) {
                    states.add(new VariableState(branch));
                }
            }
            if (offset == input.length) {
                return states.isEmpty() ? null : states.getFirst();
            }
            for (VariableState state : states) {
                state.addBranches(prefix, input, offset, incoming);
            }
        }
        return null;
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

    static Restored restoreVariable(byte[] serialized, int expectedSize) throws IOException {
        if (serialized.length == 0 || serialized.length > MAXIMUM_SERIALIZED_MODEL
                || expectedSize <= 0 || expectedSize > MAXIMUM_INPUT) {
            throw new IOException("Invalid variable pi-helix model size");
        }
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(serialized));
        int marker = input.readUnsignedByte();
        int spirals = readVarInt(input);
        int positions = readVarInt(input);
        int formula = input.readUnsignedByte();
        if (marker != 0 || spirals != LOCAL_SPIRALS || positions != LOCAL_POSITIONS
                || formula < FORMULA_FLAT || formula > FORMULA_INDEPENDENT) {
            throw new IOException("Unsupported variable pi-helix geometry");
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
                throw new IOException("Invalid variable pi-helix phase step");
            }
        }
        int streamLength = readVarInt(input);
        if (streamLength <= 0 || streamLength != input.available()) {
            throw new IOException("Invalid variable pi-helix stream");
        }
        ArithmeticDecoder decoder = new ArithmeticDecoder(input.readNBytes(streamLength));
        FrequencyTable lengths = new FrequencyTable(VARIABLE_LENGTH_CLASSES);
        FrequencyTable flags = new FrequencyTable(2);
        FrequencyTable values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
        byte[] generated = new byte[expectedSize];
        int generatedOffset = 0;
        int token = 0;
        while (generatedOffset < expectedSize) {
            int lengthClass = decoder.decode(lengths);
            int byteLength = lengthClass + 1;
            if (byteLength > expectedSize - generatedOffset) {
                throw new IOException("Variable pi-helix block exceeds the output");
            }
            int nonzero = decoder.decode(flags);
            int symbol = nonzero == 0 ? 0 : decoder.decode(values) + 1;
            long predicted = path(initial, formula, stepA, stepB, stepG, token);
            long index = predicted + (symbol <= 1 ? 0 : unzigzag(symbol - 2));
            if (!validVariableIndex(index, byteLength)) {
                if (symbol == 1) {
                    index = 0;
                } else {
                    throw new IOException("Variable pi-helix index outside the prefix");
                }
            }
            long value = tokenAt(PiHex.hexDigits(Math.toIntExact(index), byteLength * 2));
            writeToken(generated, generatedOffset, byteLength, value);
            generatedOffset += byteLength;
            token++;
        }
        int[] parameters = {0, spirals, positions, formula, initial, stepA, stepB, stepG,
                streamLength, 0, token};
        return new Restored(parameters, generated);
    }

    static String describeVariable(int[] p) {
        return "prefix=" + PREFIX_DIGITS + "; variable=1/2; helix=" + p[1] + "x" + p[2]
                + "; path=" + (p[3] == FORMULA_FLAT ? "linear" : "independent")
                + "; I0=" + p[4] + "; steps=" + p[5] + "," + p[6] + "," + p[7]
                + "; tokens=" + p[10] + "; streamBytes=" + p[8];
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

    private static Candidate buildVariable(Prefix prefix, byte[] input, VariableState state) {
        int tokenCount = state.tokenIndex;
        int[] lengthClasses = new int[tokenCount];
        int[] symbols = new int[tokenCount];
        VariableState cursor = state;
        for (int token = tokenCount - 1; token >= 0; token--) {
            lengthClasses[token] = cursor.lengthClass;
            symbols[token] = cursor.symbol;
            cursor = cursor.parent;
        }
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        FrequencyTable lengths = new FrequencyTable(VARIABLE_LENGTH_CLASSES);
        FrequencyTable flags = new FrequencyTable(2);
        FrequencyTable values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
        byte[] generated = new byte[input.length];
        int inputOffset = 0;
        int literalBytes = 0;
        for (int token = 0; token < tokenCount; token++) {
            int lengthClass = lengthClasses[token];
            int byteLength = lengthClass + 1;
            int symbol = symbols[token];
            long predicted = path(state.path, token);
            encoder.encode(lengths, lengthClass);
            encoder.encode(flags, symbol == 0 ? 0 : 1);
            if (symbol != 0) {
                encoder.encode(values, symbol - 1);
            }
            if (symbol == 1) {
                literalBytes += byteLength;
                long safe = validVariableIndex(predicted, byteLength) ? predicted : 0;
                long value = prefix.tokenAt((int) safe, byteLength * 2);
                writeToken(generated, inputOffset, byteLength, value);
            } else {
                long index = predicted + (symbol == 0 ? 0 : unzigzag(symbol - 2));
                long expected = inputToken(input, inputOffset, byteLength);
                if (!validVariableIndex(index, byteLength)
                        || prefix.tokenAt((int) index, byteLength * 2) != expected) {
                    throw new IllegalStateException("Invalid variable-beam history");
                }
                System.arraycopy(input, inputOffset, generated, inputOffset, byteLength);
            }
            inputOffset += byteLength;
        }
        byte[] stream = encoder.finish();
        int[] parameters = {0, LOCAL_SPIRALS, LOCAL_POSITIONS, state.path.formula(), state.path.initial(),
                state.path.stepA(), state.path.stepB(), state.path.stepG(), stream.length,
                literalBytes, tokenCount};
        byte[] serialized = serializeVariable(parameters, stream);
        return new Candidate(serialized, parameters, generated, serialized.length + literalBytes);
    }

    private static byte[] serializeVariable(int[] p, byte[] stream) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeByte(0);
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
            writeVarInt(output, stream.length);
            output.write(stream);
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory variable pi-helix serialization failed", exception);
        }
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

    private static boolean validVariableIndex(long index, int byteLength) {
        return index >= 0 && index <= PREFIX_DIGITS - byteLength * 2;
    }

    private static long inputToken(byte[] input, int offset, int byteLength) {
        long value = 0;
        for (int index = 0; index < byteLength; index++) {
            value = (value << 8) | Byte.toUnsignedInt(input[offset + index]);
        }
        return value;
    }

    private static void writeToken(byte[] output, int offset, int byteLength, long value) {
        for (int part = 0; part < byteLength; part++) {
            output[offset + part] = (byte) (value >>> ((byteLength - 1 - part) * 8));
        }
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

    private record VariableBranch(VariableState parent, int lengthClass, int symbol,
                                  double bits, int literalBytes) {
        private double score() {
            return bits + literalBytes * 8.0;
        }
    }

    private static final class VariableState {
        private final HelixPath path;
        private final VariableState parent;
        private final int lengthClass;
        private final int symbol;
        private final int tokenIndex;
        private final FrequencyTable lengths;
        private final FrequencyTable flags;
        private final FrequencyTable values;
        private final double bits;
        private final int literalBytes;

        private VariableState(HelixPath path) {
            this.path = path;
            parent = null;
            lengthClass = -1;
            symbol = -1;
            tokenIndex = 0;
            lengths = new FrequencyTable(VARIABLE_LENGTH_CLASSES);
            flags = new FrequencyTable(2);
            values = new FrequencyTable(CORRECTION_SYMBOLS - 1);
            bits = 0.0;
            literalBytes = 0;
        }

        private VariableState(VariableBranch branch) {
            parent = branch.parent();
            path = parent.path;
            lengthClass = branch.lengthClass();
            symbol = branch.symbol();
            tokenIndex = parent.tokenIndex + 1;
            lengths = new FrequencyTable(parent.lengths);
            flags = new FrequencyTable(parent.flags);
            values = new FrequencyTable(parent.values);
            bits = branch.bits();
            literalBytes = branch.literalBytes();
            lengths.update(lengthClass);
            int nonzero = symbol == 0 ? 0 : 1;
            flags.update(nonzero);
            if (symbol != 0) {
                values.update(symbol - 1);
            }
        }

        private void addBranches(Prefix prefix, byte[] input, int offset,
                                 List<VariableBranch>[] incoming) {
            for (int currentLength = 0; currentLength < VARIABLE_LENGTH_CLASSES; currentLength++) {
                int byteLength = currentLength + 1;
                if (byteLength > input.length - offset) {
                    continue;
                }
                long predicted = path(path, tokenIndex);
                long tokenValue = inputToken(input, offset, byteLength);
                int[] occurrences = prefix.occurrences(tokenValue, byteLength * 2);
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
                        if (candidate >= 0) {
                            double cost = incrementalCost(currentLength, candidate);
                            if (cost < cheapestCost) {
                                cheapestCost = cost;
                                cheapest = candidate;
                            }
                        }
                    }
                    if (cheapest >= 0) {
                        addSymbol(symbols, cheapest);
                    }
                }
                List<VariableBranch> local = new ArrayList<>(symbols.size() + 1);
                for (int candidate : symbols) {
                    local.add(branch(currentLength, candidate));
                }
                local.add(branch(currentLength, 1));
                local.sort(Comparator.comparingDouble(VariableBranch::score)
                        .thenComparingInt(VariableBranch::symbol));
                incoming[offset + byteLength].addAll(local.subList(0,
                        Math.min(VARIABLE_BRANCHES_PER_LENGTH, local.size())));
            }
        }

        private VariableBranch branch(int currentLength, int correction) {
            return new VariableBranch(this, currentLength, correction,
                    bits + incrementalCost(currentLength, correction),
                    literalBytes + (correction == 1 ? currentLength + 1 : 0));
        }

        private double incrementalCost(int currentLength, int correction) {
            double cost = bitCost(lengths, currentLength) + bitCost(flags, correction == 0 ? 0 : 1);
            return correction == 0 ? cost : cost + bitCost(values, correction - 1);
        }

        private static int correctionSymbol(int occurrence, long predicted) {
            long delta = occurrence - predicted;
            if (delta < -PREFIX_DIGITS || delta > PREFIX_DIGITS) {
                return -1;
            }
            return delta == 0 ? 0 : zigzag(Math.toIntExact(delta)) + 2;
        }

        private static void addSymbol(List<Integer> symbols, int candidate) {
            if (candidate >= 0 && !symbols.contains(candidate)) {
                symbols.add(candidate);
            }
        }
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
        private final LengthIndex shortTokens;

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
            shortTokens = new LengthIndex(2);
        }

        private int[] occurrences(long token, int hexDigits) {
            if (hexDigits == HEX_PER_TOKEN) {
                return occurrences[(int) token];
            }
            if (hexDigits == 2) {
                return shortTokens.occurrences(token);
            }
            throw new IllegalArgumentException("Unsupported variable token length");
        }

        private int[] occurrences(int token) {
            return occurrences[token];
        }

        private int tokenAt(int index) {
            return (int) tokenAt(index, HEX_PER_TOKEN);
        }

        private long tokenAt(int index, int hexDigits) {
            long value = 0;
            for (int digit = 0; digit < hexDigits; digit++) {
                value = (value << 4) | Character.digit(digits.charAt(index + digit), 16);
            }
            return value;
        }

        private final class LengthIndex {
            private final HashMap<Long, int[]> positions = new HashMap<>();

            private LengthIndex(int hexDigits) {
                HashMap<Long, ArrayList<Integer>> lists = new HashMap<>();
                for (int index = 0; index <= PREFIX_DIGITS - hexDigits; index++) {
                    lists.computeIfAbsent(tokenAt(index, hexDigits), ignored -> new ArrayList<>()).add(index);
                }
                for (var entry : lists.entrySet()) {
                    ArrayList<Integer> values = entry.getValue();
                    int[] indices = new int[values.size()];
                    for (int index = 0; index < indices.length; index++) {
                        indices[index] = values.get(index);
                    }
                    positions.put(entry.getKey(), indices);
                }
            }

            private int[] occurrences(long token) {
                return positions.get(token);
            }
        }
    }
}
