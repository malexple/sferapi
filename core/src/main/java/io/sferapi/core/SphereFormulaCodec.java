package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Two-part MDL codec: a quantized generator plus an exact arithmetic-coded residual. */
final class SphereFormulaCodec {
    static final int BLOCK_SIZE = 65_536;

    private static final int FAMILY_RANKS = 0;
    private static final int FAMILY_ORBIT = 1;
    private static final int FAMILY_LCG8 = 2;
    private static final int FAMILY_LCG16 = 3;
    private static final int FAMILY_PERIOD = 4;
    private static final int FAMILY_LINEAR = 5;
    private static final int FAMILY_ORBIT_SHARED = 6;
    private static final int FAMILY_ORBIT_GLOBAL = 7;
    private static final int FAMILY_LAG = 8;
    private static final int FAMILY_SINE = 9;
    // Family 10 is the original AR(2) representation with a signed short bias.
    // New archives use family 11 so that old payloads remain decodable.
    private static final int FAMILY_AR2_LEGACY = 10;
    private static final int FAMILY_AR2 = 11;
    private static final int FAMILY_SCENE = 12;
    private static final int FAMILY_PI_HELIX = 13;
    private static final int FAMILY_PI_HELIX_VARIABLE = 14;
    private static final int FAMILY_SCENE_DISCOVERY = 15;
    private static final int FAMILY_SCENE_REGIONS = 16;
    private static final int FAMILY_SCENE_REGIONS_MIXED = 17;
    private static final int RESIDUAL_ZERO = 0;
    private static final int RESIDUAL_ARITHMETIC = 1;
    private static final int RESIDUAL_FLAGGED = 2;
    private static final int FLAG_CONTEXTS = 8;
    private static final int RESIDUAL_CONTEXTUAL = 3;
    private static final int CORRECTION_CLASSES = 8;
    private static final int SYMBOLS = SphereRouteTransform.SYMBOL_COUNT;
    private static final int INITIAL_CONTEXT = SYMBOLS;
    private static final int LCG_VERIFY_VALUES = 26;
    private static final int GLOBAL_RANK_INCREMENT = 3;
    private static final int MAXIMUM_PERIOD = 1024;
    private static final double PERIOD_REDUCTION_TOLERANCE = 0.02;
    private static final double PERIOD_KEEP_ORIGINAL_MARGIN = 0.005;
    private static final int MAXIMUM_LAG = 1 << 18;
    private static final int LAG_WINDOW = 8;
    private static final int LAG_HASH_BITS = 18;
    private static final int LAG_SAMPLE_STEP = 17;
    private static final int LAG_MINIMUM_BLOCK = 4096;
    private static final int SINE_MINIMUM_BLOCK = 4096;
    private static final int SINE_COARSE_WINDOW = 4096;
    private static final int SINE_REFINE_STEPS = 30;
    private static final int SINE_PARAMETER_BYTES = 32;
    private static final double SINE_MAXIMUM_RMSE = 6.0;
    private static final double LOG_2 = 0.6931471805599453;
    private static final Model RANKS = new Model(FAMILY_RANKS, 0, 0, 0, null, null);

    private SphereFormulaCodec() {
    }

    static byte[] compress(byte[] input, int mapId) {
        return compress(input, mapId, false);
    }

    static byte[] compress(byte[] input, int mapId, boolean generatorAssisted) {
        if (input.length == 0) {
            return new byte[] {0};
        }
        SphereFixedGeometry.Geometry geometry = SphereFixedGeometry.geometry(mapId);

        // A single exact generator avoids paying for its parameters in every fixed-size block.
        // A non-zero global orbit is also tried as one block to measure the cost of model restarts.
        byte[] wholeGlobal = null;
        if (input.length > BLOCK_SIZE) {
            byte[] best = null;
            for (Model model : fitModels(input, 0, input.length, geometry, generatorAssisted)) {
                boolean zero = model.family() != FAMILY_RANKS
                        && zeroResidual(input, 0, input.length, model, geometry);
                if (zero) {
                    byte[] candidate = encodeBlock(input, 0, input.length, model, geometry, true);
                    if (best == null || candidate.length < best.length) {
                        best = candidate;
                    }
                }
                if (model.family() == FAMILY_ORBIT_GLOBAL || sharedCandidate(input, model)) {
                    byte[] candidate = encodeBlock(input, 0, input.length, model, geometry, zero);
                    if (wholeGlobal == null || candidate.length < wholeGlobal.length) {
                        wholeGlobal = candidate;
                    }
                }
            }
            if (best != null) {
                return wrapBlocks(List.of(best));
            }
        }

        int blockCount = (input.length + BLOCK_SIZE - 1) / BLOCK_SIZE;
        List<byte[]> blocks = new ArrayList<>(blockCount);
        for (int offset = 0; offset < input.length; offset += BLOCK_SIZE) {
            int length = Math.min(BLOCK_SIZE, input.length - offset);
            byte[] best = encodeBlock(input, offset, length, RANKS, geometry, false);
            for (Model model : fitModels(input, offset, length, geometry, generatorAssisted)) {
                byte[] candidate = encodeBlock(input, offset, length, model, geometry, false);
                if (candidate.length < best.length) {
                    best = candidate;
                }
            }
            blocks.add(best);
        }
        byte[] blocked = wrapBlocks(blocks);
        if (wholeGlobal != null) {
            byte[] whole = wrapBlocks(List.of(wholeGlobal));
            return whole.length < blocked.length ? whole : blocked;
        }
        return blocked;
    }

    static byte[] decompress(byte[] payload, int mapId, int originalSize) throws IOException {
        SphereFixedGeometry.Geometry geometry;
        try {
            geometry = SphereFixedGeometry.geometry(mapId);
        } catch (IllegalArgumentException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        int blockCount = readVarInt(input);
        if (originalSize == 0) {
            if (blockCount != 0 || input.available() != 0) {
                throw new IOException("Invalid empty formula payload");
            }
            return new byte[0];
        }
        if (blockCount <= 0 || blockCount > originalSize) {
            throw new IOException("Invalid formula block count");
        }

        byte[] output = new byte[originalSize];
        int outputOffset = 0;
        for (int block = 0; block < blockCount; block++) {
            int length = readVarInt(input);
            if (length <= 0 || length > originalSize - outputOffset) {
                throw new IOException("Invalid formula block length");
            }
            int family = input.readUnsignedByte();
            Model model = readModel(input, family, length);
            int residualKind = input.readUnsignedByte();
            if (residualKind < RESIDUAL_ZERO || residualKind > RESIDUAL_CONTEXTUAL
                    || residualKind >= RESIDUAL_FLAGGED && !isFlaggedFamily(family)) {
                throw new IOException("Unknown formula residual coding");
            }
            if (family == FAMILY_RANKS && residualKind == RESIDUAL_ZERO) {
                throw new IOException("Rank fallback requires a residual stream");
            }
            int orbitInitial = -1;
            if (isOrbit(family) && residualKind == RESIDUAL_ZERO) {
                orbitInitial = input.readUnsignedByte();
            }
            byte[] residual = null;
            if (residualKind != RESIDUAL_ZERO) {
                int residualLength = readVarInt(input);
                if (residualLength <= 0 || residualLength > input.available()) {
                    throw new IOException("Invalid formula residual length");
                }
                residual = input.readNBytes(residualLength);
            }
            decodeBlock(output, outputOffset, length, model, residualKind, residual,
                    orbitInitial, geometry);
            outputOffset += length;
        }
        if (outputOffset != originalSize || input.available() != 0) {
            throw new IOException("Formula payload size does not match the restored output");
        }
        return output;
    }

    private static byte[] wrapBlocks(List<byte[]> blocks) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            writeVarInt(bytes, blocks.size());
            for (byte[] block : blocks) {
                bytes.write(block);
            }
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory formula write failed", exception);
        }
    }

    private static byte[] encodeBlock(
            byte[] input,
            int offset,
            int length,
            Model model,
            SphereFixedGeometry.Geometry geometry,
            boolean knownZero
    ) {
        Residual residual = knownZero
                ? new Residual(new byte[0], true)
                : encodeResidual(input, offset, length, model, geometry);
        int residualKind = residual.zero() ? RESIDUAL_ZERO : RESIDUAL_ARITHMETIC;
        byte[] residualBytes = residual.bytes();
        if (!residual.zero() && isFlaggedFamily(model.family())) {
            byte[] flagged = encodeFlagged(input, offset, length, model);
            if (flagged != null && flagged.length < residualBytes.length) {
                residualKind = RESIDUAL_FLAGGED;
                residualBytes = flagged;
            }
            byte[] contextual = encodeContextual(input, offset, length, model);
            if (contextual != null && contextual.length < residualBytes.length) {
                residualKind = RESIDUAL_CONTEXTUAL;
                residualBytes = contextual;
            }
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(residualBytes.length + 24);
            DataOutputStream output = new DataOutputStream(bytes);
            writeVarInt(bytes, length);
            output.writeByte(model.family());
            writeModel(output, model);
            output.writeByte(residualKind);
            if (isOrbit(model.family()) && residual.zero()) {
                output.writeByte(Byte.toUnsignedInt(input[offset]));
            }
            if (!residual.zero()) {
                writeVarInt(bytes, residualBytes.length);
                output.write(residualBytes);
            }
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory formula block write failed", exception);
        }
    }

    private static List<Model> fitModels(
            byte[] input,
            int offset,
            int length,
            SphereFixedGeometry.Geometry geometry,
            boolean generatorAssisted
    ) {
        List<Model> models = new ArrayList<>();
        int[] quaternion = HornRotation.fit(input, offset, length, geometry.coordinates());
        if (quaternion != null) {
            double probeBits = addOrbitCandidates(input, offset, length, geometry, quaternion, models);
            if (probeBits < 4.0) {
                int[] refined = HornRotation.refine(input, offset, length, geometry.coordinates(), quaternion);
                if (!Arrays.equals(quaternion, refined)) {
                    addOrbitCandidates(input, offset, length, geometry, refined, models);
                }
            }
        }
        models.addAll(fitLcg(input, offset, length, 8));
        models.addAll(fitLcg(input, offset, length, 16));
        models.addAll(fitPeriods(input, offset, length));
        models.addAll(fitLags(input, offset, length));
        models.addAll(fitSines(input, offset, length));
        models.addAll(fitLinear(input, offset, length));
        for (int[] ar2 : new int[][] {Ar2Fit.fit(input, offset, length),
                Ar2Fit.fitHarmonic(input, offset, length)}) {
            if (ar2 != null) {
                models.add(new Model(FAMILY_AR2, ar2[0], ar2[2], Byte.toUnsignedInt(input[offset]),
                        null, null, ar2[1], Byte.toUnsignedInt(input[offset + 1])));
            }
        }
        if (generatorAssisted) {
            SceneFormula.Candidate scene = SceneFormula.fit(input, offset, length);
            if (scene != null) {
                models.add(new Model(FAMILY_SCENE, 0, 0, 0, null, scene.packedIndex(),
                        0, 0, scene.parameters(), scene.generated()));
            }
        }
        SceneDiscoveryFormula.Candidate discovered = SceneDiscoveryFormula.fit(input, offset, length);
        if (discovered != null) {
            models.add(new Model(FAMILY_SCENE_DISCOVERY, 0, 0, 0, null, discovered.serialized(),
                    0, 0, discovered.parameters(), discovered.generated()));
        }
        SceneRegionFormula.Candidate regions = SceneRegionFormula.fit(input, offset, length);
        if (regions != null) {
            models.add(new Model(FAMILY_SCENE_REGIONS, 0, 0, 0, null, regions.serialized(),
                    0, 0, regions.parameters(), regions.generated()));
        }
        SceneRegionFormula.Candidate mixedRegions = SceneRegionFormula.fitMixed(input, offset, length);
        if (mixedRegions != null) {
            models.add(new Model(FAMILY_SCENE_REGIONS_MIXED, 0, 0, 0, null, mixedRegions.serialized(),
                    0, 0, mixedRegions.parameters(), mixedRegions.generated()));
        }
        PiHelixFormula.Candidate helix = PiHelixFormula.fit(input, offset, length);
        if (helix != null) {
            models.add(new Model(FAMILY_PI_HELIX, 0, 0, 0, null, helix.serialized(),
                    0, 0, helix.parameters(), helix.generated()));
        }
        PiHelixFormula.Candidate variableHelix = PiHelixFormula.fitVariable(input, offset, length);
        if (variableHelix != null) {
            models.add(new Model(FAMILY_PI_HELIX_VARIABLE, 0, 0, 0, null, variableHelix.serialized(),
                    0, 0, variableHelix.parameters(), variableHelix.generated()));
        }
        return models;
    }

    private static double addOrbitCandidates(
            byte[] input,
            int offset,
            int length,
            SphereFixedGeometry.Geometry geometry,
            int[] quaternion,
            List<Model> models
    ) {
        Model orbit = new Model(FAMILY_ORBIT, 0, 0, 0, quaternion, null);
        double probeBits = orbitProbeBits(input, offset, length, orbit, geometry);
        if (probeBits >= 6.5) {
            return probeBits;
        }
        models.add(orbit);
        models.add(new Model(FAMILY_ORBIT_SHARED, 0, 0, 0, quaternion, null));
        models.add(new Model(FAMILY_ORBIT_GLOBAL, 0, 0, 0, quaternion, null));
        return probeBits;
    }

    private static double orbitProbeBits(
            byte[] input,
            int offset,
            int length,
            Model model,
            SphereFixedGeometry.Geometry geometry
    ) {
        int probeLength = Math.min(length, 1024);
        int[][] orders = copyOrders(geometry.initialOrders());
        FrequencyTable[] tables = createTables(SYMBOLS + 1, SYMBOLS);
        double bits = 0.0;
        int current = Byte.toUnsignedInt(input[offset]);
        FrequencyTable initial = tables[INITIAL_CONTEXT];
        bits += bitCost(initial, current);
        initial.update(current);
        for (int position = 1; position < probeLength; position++) {
            int predicted = SphereFixedGeometry.nearest(
                    model.quaternion(), current, geometry.coordinates());
            int target = Byte.toUnsignedInt(input[offset + position]);
            int rank = SphereRouteTransform.rankAndPromote(orders[predicted], target);
            bits += bitCost(tables[predicted], rank);
            tables[predicted].update(rank);
            current = target;
        }
        return probeLength <= 1 ? 0.0 : bits / (probeLength - 1);
    }

    private static List<Model> fitLcg(byte[] input, int offset, int length, int bits) {
        int mask = (1 << bits) - 1;
        int valueCount = bits == 8 ? length : length / 2;
        if (valueCount < LCG_VERIFY_VALUES || (bits == 16 && (length & 1) != 0)) {
            return List.of();
        }
        int first = value(input, offset, 0, bits);
        int second = value(input, offset, 1, bits);
        int verified = Math.min(valueCount, LCG_VERIFY_VALUES);
        List<Model> result = new ArrayList<>(2);
        for (int a = 0; a <= mask && result.size() < 2; a++) {
            int b = (second - a * first) & mask;
            int state = second;
            boolean valid = true;
            for (int index = 2; index < verified; index++) {
                state = (a * state + b) & mask;
                if (state != value(input, offset, index, bits)) {
                    valid = false;
                    break;
                }
            }
            if (valid) {
                result.add(new Model(bits == 8 ? FAMILY_LCG8 : FAMILY_LCG16, a, b, first, null, null));
            }
        }
        return result;
    }

    private static List<Model> fitPeriods(byte[] input, int offset, int length) {
        int maximum = Math.min(MAXIMUM_PERIOD, length / 2);
        if (maximum == 0) {
            return List.of();
        }
        List<PeriodScore> best = new ArrayList<>(4);
        double[] scoreByPeriod = new double[maximum + 1];
        Arrays.fill(scoreByPeriod, Double.NEGATIVE_INFINITY);
        for (int period = 1; period <= maximum; period++) {
            int samples = Math.min(length - period, 1024);
            double sumX = 0.0;
            double sumY = 0.0;
            double sumXX = 0.0;
            double sumYY = 0.0;
            double sumXY = 0.0;
            int matches = 0;
            for (int sample = 0; sample < samples; sample++) {
                int position = samples == 1 ? 0 : (int) ((long) sample * (length - period - 1) / (samples - 1));
                int x = Byte.toUnsignedInt(input[offset + position]);
                int y = Byte.toUnsignedInt(input[offset + position + period]);
                sumX += x;
                sumY += y;
                sumXX += (double) x * x;
                sumYY += (double) y * y;
                sumXY += (double) x * y;
                if (x == y) {
                    matches++;
                }
            }
            double denominator = Math.sqrt(Math.max(0.0, samples * sumXX - sumX * sumX)
                    * Math.max(0.0, samples * sumYY - sumY * sumY));
            double correlation = denominator == 0.0 ? 0.0 : (samples * sumXY - sumX * sumY) / denominator;
            double matchRate = (double) matches / samples;
            if (correlation < 0.15 && matchRate < 0.25) {
                continue;
            }
            PeriodScore score = new PeriodScore(period, correlation, matchRate);
            scoreByPeriod[period] = score.score();
            best.add(score);
            best.sort((left, right) -> {
                int comparison = Double.compare(right.score(), left.score());
                return comparison != 0 ? comparison : Integer.compare(left.period(), right.period());
            });
            if (best.size() > 3) {
                best.remove(best.size() - 1);
            }
        }

        List<Model> models = new ArrayList<>(best.size() * 2);
        boolean[] chosen = new boolean[maximum + 1];
        for (PeriodScore score : best) {
            int reduced = reducePeriod(score.period(), scoreByPeriod);
            addPeriodModel(input, offset, length, reduced, chosen, models);
            if (reduced != score.period()
                    && scoreByPeriod[reduced] < score.score() - PERIOD_KEEP_ORIGINAL_MARGIN) {
                addPeriodModel(input, offset, length, score.period(), chosen, models);
            }
        }
        return models;
    }

    private static int reducePeriod(int period, double[] scores) {
        double reference = scores[period];
        for (int divisor = 1; divisor <= period / 2; divisor++) {
            if (period % divisor == 0 && scores[divisor] >= reference - PERIOD_REDUCTION_TOLERANCE) {
                return divisor;
            }
        }
        return period;
    }

    private static void addPeriodModel(
            byte[] input,
            int offset,
            int length,
            int period,
            boolean[] chosen,
            List<Model> models
    ) {
        if (chosen[period]) {
            return;
        }
        chosen[period] = true;
        int[] counts = new int[SYMBOLS];
        byte[] template = new byte[period];
        for (int phase = 0; phase < period; phase++) {
            Arrays.fill(counts, 0);
            for (int position = phase; position < length; position += period) {
                counts[Byte.toUnsignedInt(input[offset + position])]++;
            }
            int mode = 0;
            for (int value = 1; value < SYMBOLS; value++) {
                if (counts[value] > counts[mode]) {
                    mode = value;
                }
            }
            template[phase] = (byte) mode;
        }
        models.add(new Model(FAMILY_PERIOD, 0, 0, 0, null, template));
    }

    private static List<Model> fitLinear(byte[] input, int offset, int length) {
        if (length < 24) {
            return List.of();
        }
        int samples = Math.min(length - 1, 4096);
        int[] previous = new int[samples];
        int[] next = new int[samples];
        int[] pairHistogram = new int[SYMBOLS * SYMBOLS];
        for (int sample = 0; sample < samples; sample++) {
            int position = samples == 1 ? 1 : 1 + (int) ((long) sample * (length - 2) / (samples - 1));
            previous[sample] = Byte.toUnsignedInt(input[offset + position - 1]);
            next[sample] = Byte.toUnsignedInt(input[offset + position]);
            pairHistogram[(previous[sample] << 8) | next[sample]]++;
        }
        int uniquePairs = 0;
        for (int count : pairHistogram) {
            if (count != 0) {
                uniquePairs++;
            }
        }
        int[] pairX = new int[uniquePairs];
        int[] pairY = new int[uniquePairs];
        int[] pairCount = new int[uniquePairs];
        int pairIndex = 0;
        for (int pair = 0; pair < pairHistogram.length; pair++) {
            if (pairHistogram[pair] != 0) {
                pairX[pairIndex] = pair >>> 8;
                pairY[pairIndex] = pair & 0xFF;
                pairCount[pairIndex] = pairHistogram[pair];
                pairIndex++;
            }
        }

        List<LinearScore> best = new ArrayList<>(5);
        int[] offsets = new int[SYMBOLS];
        for (int a = 0; a < SYMBOLS; a++) {
            Arrays.fill(offsets, 0);
            int bestB = 0;
            for (int pair = 0; pair < uniquePairs; pair++) {
                int b = (pairY[pair] - a * pairX[pair]) & 0xFF;
                offsets[b] += pairCount[pair];
                if (offsets[b] > offsets[bestB]) {
                    bestB = b;
                }
            }
            best.add(new LinearScore(a, bestB, offsets[bestB]));
            best.sort((left, right) -> {
                int comparison = Integer.compare(right.zeros(), left.zeros());
                if (comparison != 0) {
                    return comparison;
                }
                comparison = Integer.compare(left.a(), right.a());
                return comparison != 0 ? comparison : Integer.compare(left.b(), right.b());
            });
            if (best.size() > 4) {
                best.remove(best.size() - 1);
            }
        }
        List<Model> models = new ArrayList<>(best.size());
        for (LinearScore score : best) {
            models.add(new Model(FAMILY_LINEAR, score.a(), score.b(),
                    Byte.toUnsignedInt(input[offset]), null, null));
        }
        return models;
    }

    private static Residual encodeResidual(
            byte[] input,
            int offset,
            int length,
            Model model,
            SphereFixedGeometry.Geometry geometry
    ) {
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        boolean zero = model.family() != FAMILY_RANKS;
        switch (model.family()) {
            case FAMILY_RANKS -> {
                int[][] orders = copyOrders(geometry.initialOrders());
                FrequencyTable[] tables = createTables(SYMBOLS + 1, SYMBOLS);
                int current = -1;
                for (int position = 0; position < length; position++) {
                    int target = Byte.toUnsignedInt(input[offset + position]);
                    int context = current < 0 ? INITIAL_CONTEXT : current;
                    int rank = current < 0
                            ? target
                            : SphereRouteTransform.rankAndPromote(orders[current], target);
                    encoder.encode(tables[context], rank);
                    current = target;
                }
            }
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                int[][] orders = copyOrders(geometry.initialOrders());
                boolean shared = model.family() == FAMILY_ORBIT_SHARED;
                boolean globalOnly = model.family() == FAMILY_ORBIT_GLOBAL;
                FrequencyTable[] tables = shared ? new FrequencyTable[SYMBOLS]
                        : globalOnly ? null : createTables(SYMBOLS + 1, SYMBOLS);
                FrequencyTable initial = shared || globalOnly
                        ? new FrequencyTable(SYMBOLS)
                        : tables[INITIAL_CONTEXT];
                FrequencyTable global = globalOnly ? new FrequencyTable(SYMBOLS, GLOBAL_RANK_INCREMENT)
                        : shared ? new FrequencyTable(SYMBOLS) : null;
                int current = Byte.toUnsignedInt(input[offset]);
                encoder.encode(initial, current);
                for (int position = 1; position < length; position++) {
                    int predicted = SphereFixedGeometry.nearest(
                            model.quaternion(), current, geometry.coordinates());
                    int target = Byte.toUnsignedInt(input[offset + position]);
                    int rank = SphereRouteTransform.rankAndPromote(orders[predicted], target);
                    FrequencyTable table = globalOnly ? global : tables[predicted];
                    if (shared && table == null) {
                        table = new FrequencyTable(global);
                        tables[predicted] = table;
                    }
                    encoder.encode(table, rank);
                    if (shared) {
                        global.update(rank);
                    }
                    zero &= rank == 0;
                    current = target;
                }
            }
            case FAMILY_LCG8 -> {
                FrequencyTable[] tables = createTables(SYMBOLS, SYMBOLS);
                int state = model.seed();
                for (int position = 1; position < length; position++) {
                    int predicted = (model.a() * state + model.b()) & 0xFF;
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    encoder.encode(tables[predicted], residual);
                    zero &= residual == 0;
                    state = actual;
                }
            }
            case FAMILY_LCG16 -> {
                requireEvenLcgBlock(length);
                FrequencyTable[] highTables = createTables(SYMBOLS, SYMBOLS);
                FrequencyTable[] lowTables = createTables(SYMBOLS, SYMBOLS);
                int state = model.seed();
                for (int position = 2; position < length; position += 2) {
                    int predicted = (model.a() * state + model.b()) & 0xFFFF;
                    int actual = value(input, offset, position / 2, 16);
                    int residual = (actual - predicted) & 0xFFFF;
                    int high = residual >>> 8;
                    int low = residual & 0xFF;
                    encoder.encode(highTables[predicted >>> 8], high);
                    encoder.encode(lowTables[predicted & 0xFF], low);
                    zero &= residual == 0;
                    state = actual;
                }
            }
            case FAMILY_PERIOD -> {
                FrequencyTable[] tables = createTables(SYMBOLS, SYMBOLS);
                byte[] template = model.template();
                for (int position = 0; position < length; position++) {
                    int predicted = Byte.toUnsignedInt(template[position % template.length]);
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    encoder.encode(tables[predicted], residual);
                    zero &= residual == 0;
                }
            }
            case FAMILY_LINEAR -> {
                FrequencyTable[] tables = createTables(SYMBOLS, SYMBOLS);
                int previous = model.seed();
                for (int position = 1; position < length; position++) {
                    int predicted = (model.a() * previous + model.b()) & 0xFF;
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    encoder.encode(tables[predicted], residual);
                    zero &= residual == 0;
                    previous = actual;
                }
            }
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> {
                FrequencyTable[] tables = createTables(SYMBOLS, SYMBOLS);
                for (int position = 2; position < length; position++) {
                    int previous = Byte.toUnsignedInt(input[offset + position - 1]);
                    int predicted = flaggedPrediction(model, input, offset, position, previous);
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    encoder.encode(tables[predicted], residual);
                    zero &= residual == 0;
                }
            }
            case FAMILY_LAG, FAMILY_SINE, FAMILY_SCENE, FAMILY_PI_HELIX, FAMILY_PI_HELIX_VARIABLE, FAMILY_SCENE_DISCOVERY, FAMILY_SCENE_REGIONS, FAMILY_SCENE_REGIONS_MIXED -> {
                FrequencyTable[] tables = createTables(SYMBOLS, SYMBOLS);
                for (int position = 0; position < length; position++) {
                    int predicted = flaggedPrediction(model, input, offset, position, 0);
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    encoder.encode(tables[predicted], residual);
                    zero &= residual == 0;
                }
            }
            default -> throw new IllegalStateException("Unknown formula family");
        }
        return new Residual(zero ? new byte[0] : encoder.finish(), zero);
    }

    private static boolean zeroResidual(
            byte[] input,
            int offset,
            int length,
            Model model,
            SphereFixedGeometry.Geometry geometry
    ) {
        switch (model.family()) {
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                int current = Byte.toUnsignedInt(input[offset]);
                for (int position = 1; position < length; position++) {
                    int predicted = SphereFixedGeometry.nearest(
                            model.quaternion(), current, geometry.coordinates());
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    if (predicted != actual) {
                        return false;
                    }
                    current = actual;
                }
                return true;
            }
            case FAMILY_LCG8 -> {
                int state = model.seed();
                for (int position = 1; position < length; position++) {
                    state = (model.a() * state + model.b()) & 0xFF;
                    if (state != Byte.toUnsignedInt(input[offset + position])) {
                        return false;
                    }
                }
                return true;
            }
            case FAMILY_LCG16 -> {
                requireEvenLcgBlock(length);
                int state = model.seed();
                for (int position = 2; position < length; position += 2) {
                    state = (model.a() * state + model.b()) & 0xFFFF;
                    if (state != value(input, offset, position / 2, 16)) {
                        return false;
                    }
                }
                return true;
            }
            case FAMILY_PERIOD -> {
                byte[] template = model.template();
                for (int position = 0; position < length; position++) {
                    if (input[offset + position] != template[position % template.length]) {
                        return false;
                    }
                }
                return true;
            }
            case FAMILY_LINEAR -> {
                int previous = model.seed();
                for (int position = 1; position < length; position++) {
                    previous = (model.a() * previous + model.b()) & 0xFF;
                    if (previous != Byte.toUnsignedInt(input[offset + position])) {
                        return false;
                    }
                }
                return true;
            }
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> {
                for (int position = 2; position < length; position++) {
                    int previous = Byte.toUnsignedInt(input[offset + position - 1]);
                    if (flaggedPrediction(model, input, offset, position, previous)
                            != Byte.toUnsignedInt(input[offset + position])) {
                        return false;
                    }
                }
                return true;
            }
            case FAMILY_LAG, FAMILY_SINE, FAMILY_SCENE, FAMILY_PI_HELIX, FAMILY_PI_HELIX_VARIABLE, FAMILY_SCENE_DISCOVERY, FAMILY_SCENE_REGIONS, FAMILY_SCENE_REGIONS_MIXED -> {
                for (int position = 0; position < length; position++) {
                    if (flaggedPrediction(model, input, offset, position, 0)
                            != Byte.toUnsignedInt(input[offset + position])) {
                        return false;
                    }
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void decodeBlock(
            byte[] output,
            int offset,
            int length,
            Model model,
            int residualKind,
            byte[] residual,
            int orbitInitial,
            SphereFixedGeometry.Geometry geometry
    ) throws IOException {
        if (residualKind == RESIDUAL_FLAGGED) {
            decodeFlagged(output, offset, length, model, residual);
            return;
        }
        if (residualKind == RESIDUAL_CONTEXTUAL) {
            decodeContextual(output, offset, length, model, residual);
            return;
        }
        boolean zero = residualKind == RESIDUAL_ZERO;
        switch (model.family()) {
            case FAMILY_RANKS -> decodeRanks(output, offset, length, residual, geometry);
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> decodeOrbit(output, offset, length, model, residual, zero,
                    orbitInitial, geometry);
            case FAMILY_LCG8 -> decodeLcg8(output, offset, length, model, residual, zero);
            case FAMILY_LCG16 -> decodeLcg16(output, offset, length, model, residual, zero);
            case FAMILY_PERIOD -> decodePeriod(output, offset, length, model, residual, zero);
            case FAMILY_LINEAR -> decodeLinear(output, offset, length, model, residual, zero);
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> decodeAr2(output, offset, length, model, residual, zero);
            case FAMILY_LAG, FAMILY_SINE, FAMILY_SCENE, FAMILY_PI_HELIX, FAMILY_PI_HELIX_VARIABLE, FAMILY_SCENE_DISCOVERY, FAMILY_SCENE_REGIONS, FAMILY_SCENE_REGIONS_MIXED -> decodeLag(output, offset, length, model, residual, zero);
            default -> throw new IOException("Unknown formula family");
        }
    }

    private static void decodeRanks(
            byte[] output,
            int offset,
            int length,
            byte[] residual,
            SphereFixedGeometry.Geometry geometry
    ) {
        ArithmeticDecoder decoder = new ArithmeticDecoder(residual);
        int[][] orders = copyOrders(geometry.initialOrders());
        FrequencyTable[] tables = createTables(SYMBOLS + 1, SYMBOLS);
        int current = -1;
        for (int position = 0; position < length; position++) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            int rank = decoder.decode(tables[context]);
            int target;
            if (current < 0) {
                target = rank;
            } else {
                target = orders[current][rank];
                SphereRouteTransform.promote(orders[current], rank);
            }
            output[offset + position] = (byte) target;
            current = target;
        }
    }

    private static void decodeOrbit(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero,
            int orbitInitial,
            SphereFixedGeometry.Geometry geometry
    ) {
        int current;
        ArithmeticDecoder decoder = null;
        int[][] orders = null;
        boolean shared = model.family() == FAMILY_ORBIT_SHARED;
        boolean globalOnly = model.family() == FAMILY_ORBIT_GLOBAL;
        FrequencyTable[] tables = null;
        FrequencyTable global = null;
        if (zero) {
            current = orbitInitial;
        } else {
            decoder = new ArithmeticDecoder(residual);
            orders = copyOrders(geometry.initialOrders());
            if (shared || globalOnly) {
                tables = shared ? new FrequencyTable[SYMBOLS] : null;
                global = globalOnly ? new FrequencyTable(SYMBOLS, GLOBAL_RANK_INCREMENT)
                        : new FrequencyTable(SYMBOLS);
                FrequencyTable initial = new FrequencyTable(SYMBOLS);
                current = decoder.decode(initial);
            } else {
                tables = createTables(SYMBOLS + 1, SYMBOLS);
                current = decoder.decode(tables[INITIAL_CONTEXT]);
            }
        }
        output[offset] = (byte) current;
        for (int position = 1; position < length; position++) {
            int predicted = SphereFixedGeometry.nearest(
                    model.quaternion(), current, geometry.coordinates());
            if (zero) {
                current = predicted;
            } else {
                FrequencyTable table = globalOnly ? global : tables[predicted];
                if (shared && table == null) {
                    table = new FrequencyTable(global);
                    tables[predicted] = table;
                }
                int rank = decoder.decode(table);
                if (shared) {
                    global.update(rank);
                }
                current = orders[predicted][rank];
                SphereRouteTransform.promote(orders[predicted], rank);
            }
            output[offset + position] = (byte) current;
        }
    }

    private static void decodeLcg8(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) {
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] tables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        int state = model.seed();
        output[offset] = (byte) state;
        for (int position = 1; position < length; position++) {
            int predicted = (model.a() * state + model.b()) & 0xFF;
            int correction = zero ? 0 : decoder.decode(tables[predicted]);
            state = (predicted + correction) & 0xFF;
            output[offset + position] = (byte) state;
        }
    }

    private static void decodeLcg16(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) throws IOException {
        if ((length & 1) != 0 || length < 2) {
            throw new IOException("LCG16 requires a non-empty even block");
        }
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] highTables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        FrequencyTable[] lowTables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        int state = model.seed();
        output[offset] = (byte) (state >>> 8);
        output[offset + 1] = (byte) state;
        for (int position = 2; position < length; position += 2) {
            int predicted = (model.a() * state + model.b()) & 0xFFFF;
            int correction = 0;
            if (!zero) {
                int high = decoder.decode(highTables[predicted >>> 8]);
                int low = decoder.decode(lowTables[predicted & 0xFF]);
                correction = (high << 8) | low;
            }
            state = (predicted + correction) & 0xFFFF;
            output[offset + position] = (byte) (state >>> 8);
            output[offset + position + 1] = (byte) state;
        }
    }

    private static void decodePeriod(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) {
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] tables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        byte[] template = model.template();
        for (int position = 0; position < length; position++) {
            int predicted = Byte.toUnsignedInt(template[position % template.length]);
            int correction = zero ? 0 : decoder.decode(tables[predicted]);
            output[offset + position] = (byte) ((predicted + correction) & 0xFF);
        }
    }

    private static void decodeLinear(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) {
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] tables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        int previous = model.seed();
        output[offset] = (byte) previous;
        for (int position = 1; position < length; position++) {
            int predicted = (model.a() * previous + model.b()) & 0xFF;
            int correction = zero ? 0 : decoder.decode(tables[predicted]);
            previous = (predicted + correction) & 0xFF;
            output[offset + position] = (byte) previous;
        }
    }

    private static Model readModel(DataInputStream input, int family, int length) throws IOException {
        return switch (family) {
            case FAMILY_RANKS -> RANKS;
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                int[] quaternion = new int[4];
                for (int index = 0; index < 4; index++) {
                    quaternion[index] = input.readShort();
                }
                yield new Model(family, 0, 0, 0, quaternion, null);
            }
            case FAMILY_LCG8 -> new Model(family, input.readUnsignedByte(), input.readUnsignedByte(),
                    input.readUnsignedByte(), null, null);
            case FAMILY_LCG16 -> new Model(family, input.readUnsignedShort(), input.readUnsignedShort(),
                    input.readUnsignedShort(), null, null);
            case FAMILY_PERIOD -> {
                int period = readVarInt(input);
                if (period <= 0 || period > length) {
                    throw new IOException("Invalid formula period");
                }
                byte[] template = input.readNBytes(period);
                if (template.length != period) {
                    throw new EOFException("Truncated period template");
                }
                yield new Model(family, 0, 0, 0, null, template);
            }
            case FAMILY_LINEAR -> new Model(family, input.readUnsignedByte(), input.readUnsignedByte(),
                    input.readUnsignedByte(), null, null);
            case FAMILY_SINE -> {
                byte[] raw = input.readNBytes(SINE_PARAMETER_BYTES);
                if (raw.length != SINE_PARAMETER_BYTES) {
                    throw new EOFException("Truncated sine parameters");
                }
                yield new Model(family, 0, 0, 0, null, raw);
            }
            case FAMILY_AR2_LEGACY -> {
                int a1 = input.readShort();
                int a2 = input.readShort();
                int bias = input.readShort();
                int seed = input.readUnsignedByte();
                int seed2 = input.readUnsignedByte();
                yield new Model(family, a1, bias, seed, null, null, a2, seed2);
            }
            case FAMILY_AR2 -> {
                int a1 = input.readShort();
                int a2 = input.readShort();
                int bias = readSignedVarInt(input);
                int seed = input.readUnsignedByte();
                int seed2 = input.readUnsignedByte();
                yield new Model(family, a1, bias, seed, null, null, a2, seed2);
            }
            case FAMILY_SCENE -> {
                int indexLength = readVarInt(input);
                if (indexLength <= 0 || indexLength > 64 || indexLength > input.available()) {
                    throw new IOException("Invalid scene index length");
                }
                byte[] packedIndex = input.readNBytes(indexLength);
                try {
                    int[] parameters = SceneFormula.unpack(packedIndex);
                    byte[] generated = SceneFormula.render(parameters, length);
                    yield new Model(family, 0, 0, 0, null, packedIndex, 0, 0, parameters, generated);
                } catch (IllegalArgumentException exception) {
                    throw new IOException("Invalid scene formula index", exception);
                }
            }
            case FAMILY_PI_HELIX -> {
                int modelLength = readVarInt(input);
                if (modelLength <= 0 || modelLength > 65_536 || modelLength > input.available()) {
                    throw new IOException("Invalid pi-helix model length");
                }
                byte[] serialized = input.readNBytes(modelLength);
                PiHelixFormula.Restored restored = PiHelixFormula.restore(serialized, length);
                yield new Model(family, 0, 0, 0, null, serialized, 0, 0,
                        restored.parameters(), restored.generated());
            }
            case FAMILY_PI_HELIX_VARIABLE -> {
                int modelLength = readVarInt(input);
                if (modelLength <= 0 || modelLength > 65_536 || modelLength > input.available()) {
                    throw new IOException("Invalid variable pi-helix model length");
                }
                byte[] serialized = input.readNBytes(modelLength);
                PiHelixFormula.Restored restored = PiHelixFormula.restoreVariable(serialized, length);
                yield new Model(family, 0, 0, 0, null, serialized, 0, 0,
                        restored.parameters(), restored.generated());
            }
            case FAMILY_SCENE_DISCOVERY -> {
                int modelLength = readVarInt(input);
                if (modelLength <= 0 || modelLength > 16_384 || modelLength > input.available()) {
                    throw new IOException("Invalid discovered scene model length");
                }
                byte[] serialized = input.readNBytes(modelLength);
                SceneDiscoveryFormula.Restored restored = SceneDiscoveryFormula.restore(serialized, length);
                yield new Model(family, 0, 0, 0, null, serialized, 0, 0,
                        restored.parameters(), restored.generated());
            }
            case FAMILY_SCENE_REGIONS -> {
                int modelLength = readVarInt(input);
                if (modelLength <= 0 || modelLength > 32_768 || modelLength > input.available()) {
                    throw new IOException("Invalid regional scene model length");
                }
                byte[] serialized = input.readNBytes(modelLength);
                SceneRegionFormula.Restored restored = SceneRegionFormula.restore(serialized, length);
                yield new Model(family, 0, 0, 0, null, serialized, 0, 0,
                        restored.parameters(), restored.generated());
            }
            case FAMILY_SCENE_REGIONS_MIXED -> {
                int modelLength = readVarInt(input);
                if (modelLength <= 0 || modelLength > 40_000 || modelLength > input.available()) {
                    throw new IOException("Invalid mixed regional scene model length");
                }
                byte[] serialized = input.readNBytes(modelLength);
                SceneRegionFormula.Restored restored = SceneRegionFormula.restoreMixed(serialized, length);
                yield new Model(family, 0, 0, 0, null, serialized, 0, 0,
                        restored.parameters(), restored.generated());
            }
            case FAMILY_LAG -> {
                int lag = readVarInt(input);
                if (lag <= 0 || lag > MAXIMUM_LAG) {
                    throw new IOException("Invalid formula lag");
                }
                yield new Model(family, lag, 0, 0, null, null);
            }
            default -> throw new IOException("Unknown formula family: " + family);
        };
    }

    private static void writeModel(DataOutputStream output, Model model) throws IOException {
        switch (model.family()) {
            case FAMILY_RANKS -> {
            }
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                for (int component : model.quaternion()) {
                    output.writeShort(component);
                }
            }
            case FAMILY_LCG8 -> {
                output.writeByte(model.a());
                output.writeByte(model.b());
                output.writeByte(model.seed());
            }
            case FAMILY_LCG16 -> {
                output.writeShort(model.a());
                output.writeShort(model.b());
                output.writeShort(model.seed());
            }
            case FAMILY_PERIOD -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_LINEAR -> {
                output.writeByte(model.a());
                output.writeByte(model.b());
                output.writeByte(model.seed());
            }
            case FAMILY_LAG -> writeVarInt(output, model.a());
            case FAMILY_SINE -> output.write(model.template());
            case FAMILY_SCENE -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_PI_HELIX -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_PI_HELIX_VARIABLE -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_SCENE_DISCOVERY -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_SCENE_REGIONS -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_SCENE_REGIONS_MIXED -> {
                writeVarInt(output, model.template().length);
                output.write(model.template());
            }
            case FAMILY_AR2 -> {
                output.writeShort(model.a());
                output.writeShort(model.c());
                writeSignedVarInt(output, model.b());
                output.writeByte(model.seed());
                output.writeByte(model.seed2());
            }
            default -> throw new IllegalStateException("Unknown formula family");
        }
    }

    private static int value(byte[] input, int offset, int index, int bits) {
        if (bits == 8) {
            return Byte.toUnsignedInt(input[offset + index]);
        }
        int position = offset + index * 2;
        return (Byte.toUnsignedInt(input[position]) << 8) | Byte.toUnsignedInt(input[position + 1]);
    }

    private static boolean isOrbit(int family) {
        return family == FAMILY_ORBIT || family == FAMILY_ORBIT_SHARED || family == FAMILY_ORBIT_GLOBAL;
    }

    private static void requireEvenLcgBlock(int length) {
        if ((length & 1) != 0) {
            throw new IllegalArgumentException("LCG16 requires an even block");
        }
    }

    private static int sinePrediction(Model model, int index) {
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(model.template());
        double angle = buffer.getDouble(24) * (double) index;
        double value = buffer.getDouble(0)
                + buffer.getDouble(8) * StrictMath.cos(angle)
                + buffer.getDouble(16) * StrictMath.sin(angle);
        return (int) (((long) StrictMath.floor(value + 0.5)) & 0xFF);
    }

    /** Least-squares c + a*cos(wg) + b*sin(wg); returns {c, a, b, squaredError} or null. */
    private static double[] sineFit(byte[] input, int offset, int count, double omega) {
        double sc = 0.0;
        double ss = 0.0;
        double scc = 0.0;
        double sss = 0.0;
        double scs = 0.0;
        double sx = 0.0;
        double sxc = 0.0;
        double sxs = 0.0;
        double sxx = 0.0;
        for (int step = 0; step < count; step++) {
            double angle = omega * (double) (offset + step);
            double cosine = StrictMath.cos(angle);
            double sine = StrictMath.sin(angle);
            double x = Byte.toUnsignedInt(input[offset + step]);
            sc += cosine;
            ss += sine;
            scc += cosine * cosine;
            sss += sine * sine;
            scs += cosine * sine;
            sx += x;
            sxc += x * cosine;
            sxs += x * sine;
            sxx += x * x;
        }
        double n = count;
        double minor = scc * sss - scs * scs;
        double det = n * minor - sc * (sc * sss - scs * ss) + ss * (sc * scs - scc * ss);
        if (Math.abs(det) < 1e-6) {
            return null;
        }
        double c = (sx * minor - sc * (sxc * sss - scs * sxs) + ss * (sxc * scs - scc * sxs)) / det;
        double a = (n * (sxc * sss - scs * sxs) - sx * (sc * sss - scs * ss) + ss * (sc * sxs - sxc * ss)) / det;
        double b = (n * (scc * sxs - sxc * scs) - sc * (sc * sxs - sxc * ss) + sx * (sc * scs - scc * ss)) / det;
        double error = sxx - (c * sx + a * sxc + b * sxs);
        return new double[] {c, a, b, Math.max(0.0, error)};
    }

    private static double sineError(byte[] input, int offset, int count, double omega) {
        double[] fit = sineFit(input, offset, count, omega);
        return fit == null ? Double.POSITIVE_INFINITY : fit[3];
    }

    private static double refineOmega(byte[] input, int offset, int count, double center, double halfWidth) {
        final double ratio = 0.6180339887498949;
        double low = center - halfWidth;
        double high = center + halfWidth;
        double left = high - ratio * (high - low);
        double right = low + ratio * (high - low);
        double leftError = sineError(input, offset, count, left);
        double rightError = sineError(input, offset, count, right);
        for (int step = 0; step < SINE_REFINE_STEPS; step++) {
            if (leftError < rightError) {
                high = right;
                right = left;
                rightError = leftError;
                left = high - ratio * (high - low);
                leftError = sineError(input, offset, count, left);
            } else {
                low = left;
                left = right;
                leftError = rightError;
                right = low + ratio * (high - low);
                rightError = sineError(input, offset, count, right);
            }
        }
        return 0.5 * (low + high);
    }

    private static List<Model> fitSines(byte[] input, int offset, int length) {
        if (length < SINE_MINIMUM_BLOCK || length > BLOCK_SIZE) {
            return List.of();
        }
        int window = SINE_COARSE_WINDOW;
        double mean = 0.0;
        int smooth = 0;
        for (int step = 0; step < window; step++) {
            int value = Byte.toUnsignedInt(input[offset + step]);
            mean += value;
            if (step > 0 && Math.abs(value - Byte.toUnsignedInt(input[offset + step - 1])) <= 4) {
                smooth++;
            }
        }
        mean /= window;
        if (smooth < window * 0.9) {
            return List.of();
        }
        double[] centered = new double[window];
        double energy = 0.0;
        for (int step = 0; step < window; step++) {
            centered[step] = Byte.toUnsignedInt(input[offset + step]) - mean;
            energy += centered[step] * centered[step];
        }
        if (energy < window * 36.0) {
            return List.of();
        }
        double bestPower = 0.0;
        double omega = 0.0;
        for (int index = 6; index <= window; index++) {
            double candidate = Math.PI * index / window;
            double coefficient = 2.0 * StrictMath.cos(candidate);
            double first = 0.0;
            double second = 0.0;
            for (int step = 0; step < window; step++) {
                double current = centered[step] + coefficient * first - second;
                second = first;
                first = current;
            }
            double power = first * first + second * second - coefficient * first * second;
            if (power > bestPower) {
                bestPower = power;
                omega = candidate;
            }
        }
        if (omega == 0.0 || 2.0 * bestPower < 0.4 * window * energy) {
            return List.of();
        }
        int previousCount = 0;
        int[] stages = {window, Math.min(length, 4 * window), length};
        for (int stage = 0; stage < stages.length; stage++) {
            int count = stages[stage];
            if (count == previousCount) {
                continue;
            }
            omega = refineOmega(input, offset, count, omega, Math.PI / count);
            previousCount = count;
        }
        double[] fit = sineFit(input, offset, length, omega);
        if (fit == null || Math.sqrt(fit[3] / length) > SINE_MAXIMUM_RMSE) {
            return List.of();
        }
        byte[] template = java.nio.ByteBuffer.allocate(SINE_PARAMETER_BYTES)
                .putDouble(fit[0]).putDouble(fit[1]).putDouble(fit[2]).putDouble(omega).array();
        return List.of(new Model(FAMILY_SINE, 0, 0, 0, null, template));
    }

    private static boolean startsAtZero(Model model) {
        return model.family() == FAMILY_PERIOD || model.family() == FAMILY_LAG
                || model.family() == FAMILY_SINE || model.family() == FAMILY_SCENE
                || model.family() == FAMILY_PI_HELIX || model.family() == FAMILY_PI_HELIX_VARIABLE
                || model.family() == FAMILY_SCENE_DISCOVERY || model.family() == FAMILY_SCENE_REGIONS
                || model.family() == FAMILY_SCENE_REGIONS_MIXED;
    }

    private static boolean sharedCandidate(byte[] input, Model model) {
        if (model.family() == FAMILY_SCENE_DISCOVERY || model.family() == FAMILY_SCENE_REGIONS
                || model.family() == FAMILY_SCENE_REGIONS_MIXED) {
            return true;
        }
        if (model.family() != FAMILY_PERIOD && model.family() != FAMILY_LAG
                && model.family() != FAMILY_SCENE && model.family() != FAMILY_PI_HELIX
                && model.family() != FAMILY_PI_HELIX_VARIABLE) {
            return false;
        }
        long hits = 0;
        for (int position = 0; position < input.length; position++) {
            if (flaggedPrediction(model, input, 0, position, 0) == Byte.toUnsignedInt(input[position])) {
                hits++;
            }
        }
        return hits * 2L >= input.length;
    }

    private static void decodeAr2(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) throws IOException {
        if (length < 2) {
            throw new IOException("AR2 requires at least two seed bytes");
        }
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] tables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        output[offset] = (byte) model.seed();
        output[offset + 1] = (byte) model.seed2();
        for (int position = 2; position < length; position++) {
            int previous = Byte.toUnsignedInt(output[offset + position - 1]);
            int predicted = flaggedPrediction(model, output, offset, position, previous);
            int correction = zero ? 0 : decoder.decode(tables[predicted]);
            output[offset + position] = (byte) ((predicted + correction) & 0xFF);
        }
    }

    private static void decodeLag(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual,
            boolean zero
    ) {
        ArithmeticDecoder decoder = zero ? null : new ArithmeticDecoder(residual);
        FrequencyTable[] tables = zero ? null : createTables(SYMBOLS, SYMBOLS);
        for (int position = 0; position < length; position++) {
            int predicted = flaggedPrediction(model, output, offset, position, 0);
            int correction = zero ? 0 : decoder.decode(tables[predicted]);
            output[offset + position] = (byte) ((predicted + correction) & 0xFF);
        }
    }

    private static long lagWindow(byte[] data, int index) {
        long value = 0;
        for (int step = 0; step < LAG_WINDOW; step++) {
            value = (value << 8) | (data[index + step] & 0xFFL);
        }
        return value;
    }

    private static boolean uniformWindow(long value) {
        return value == (value & 0xFFL) * 0x0101010101010101L;
    }

    private static int lagHash(long value) {
        return (int) ((value * 0x9E3779B97F4A7C15L) >>> (64 - LAG_HASH_BITS));
    }

    /** Finds the most common repeat distance above MAXIMUM_PERIOD (period models cover shorter ones). */
    private static List<Model> fitLags(byte[] input, int offset, int length) {
        if (length < LAG_MINIMUM_BLOCK) {
            return List.of();
        }
        int start = Math.max(0, offset - MAXIMUM_LAG);
        int end = offset + length - LAG_WINDOW;
        int[] table = new int[1 << LAG_HASH_BITS];
        java.util.HashMap<Integer, Integer> votes = new java.util.HashMap<>();
        int samples = 0;
        for (int position = start; position <= end; position++) {
            int insert = position - MAXIMUM_PERIOD - 1;
            if (insert >= start) {
                long key = lagWindow(input, insert);
                if (!uniformWindow(key)) {
                    table[lagHash(key)] = insert + 1;
                }
            }
            if (position >= offset && (position - offset) % LAG_SAMPLE_STEP == 0) {
                long key = lagWindow(input, position);
                if (uniformWindow(key)) {
                    continue;
                }
                samples++;
                int candidate = table[lagHash(key)] - 1;
                if (candidate >= 0 && lagWindow(input, candidate) == key) {
                    votes.merge(position - candidate, 1, Integer::sum);
                }
            }
        }
        if (samples < 16) {
            return List.of();
        }
        int bestLag = 0;
        int bestVotes = 0;
        int secondLag = 0;
        int secondVotes = 0;
        for (java.util.Map.Entry<Integer, Integer> entry : votes.entrySet()) {
            int lag = entry.getKey();
            int count = entry.getValue();
            if (count > bestVotes || (count == bestVotes && lag < bestLag)) {
                secondLag = bestLag;
                secondVotes = bestVotes;
                bestLag = lag;
                bestVotes = count;
            } else if (count > secondVotes || (count == secondVotes && lag < secondLag)) {
                secondLag = lag;
                secondVotes = count;
            }
        }
        List<Model> models = new ArrayList<>(2);
        int threshold = Math.max(8, samples / 10);
        if (bestVotes >= threshold) {
            models.add(new Model(FAMILY_LAG, bestLag, 0, 0, null, null));
        }
        if (secondVotes >= threshold) {
            models.add(new Model(FAMILY_LAG, secondLag, 0, 0, null, null));
        }
        return models;
    }

    private static boolean isFlaggedFamily(int family) {
        return family == FAMILY_LCG8 || family == FAMILY_PERIOD || family == FAMILY_LINEAR
                || family == FAMILY_LAG || family == FAMILY_SINE || family == FAMILY_SCENE
                || family == FAMILY_PI_HELIX || family == FAMILY_PI_HELIX_VARIABLE
                || family == FAMILY_SCENE_DISCOVERY || family == FAMILY_SCENE_REGIONS
                || family == FAMILY_SCENE_REGIONS_MIXED || isAr2Family(family);
    }

    private static boolean isAr2Family(int family) {
        return family == FAMILY_AR2_LEGACY || family == FAMILY_AR2;
    }

    private static void writeSignedVarInt(DataOutputStream output, int value) throws IOException {
        writeVarInt(output, (value << 1) ^ (value >> 31));
    }

    private static int readSignedVarInt(DataInputStream input) throws IOException {
        int raw = readVarInt(input);
        return (raw >>> 1) ^ -(raw & 1);
    }

    private static int ar2Prediction(Model model, int previous, int previous2) {
        long value = (long) model.a() * previous + (long) model.c() * previous2 + model.b();
        return SphereFixedGeometry.roundShift(value, 14) & 0xFF;
    }

    private static int historyBytes(Model model) {
        if (isAr2Family(model.family())) {
            return 2;
        }
        return startsAtZero(model) ? 0 : 1;
    }

    private static int flaggedPrediction(Model model, byte[] data, int offset, int position, int previous) {
        if (model.family() == FAMILY_PERIOD) {
            byte[] template = model.template();
            return Byte.toUnsignedInt(template[position % template.length]);
        }
        if (model.family() == FAMILY_SINE) {
            return sinePrediction(model, offset + position);
        }
        if (model.family() == FAMILY_SCENE) {
            return Byte.toUnsignedInt(model.generated()[offset + position]);
        }
        if (model.family() == FAMILY_PI_HELIX || model.family() == FAMILY_PI_HELIX_VARIABLE
                || model.family() == FAMILY_SCENE_DISCOVERY || model.family() == FAMILY_SCENE_REGIONS
                || model.family() == FAMILY_SCENE_REGIONS_MIXED) {
            return Byte.toUnsignedInt(model.generated()[offset + position]);
        }
        if (isAr2Family(model.family())) {
            int index = offset + position;
            int previous2 = index > 1 ? Byte.toUnsignedInt(data[index - 2]) : model.seed();
            return ar2Prediction(model, previous, previous2);
        }
        if (model.family() == FAMILY_LAG) {
            int index = offset + position;
            if (index >= model.a()) {
                return Byte.toUnsignedInt(data[index - model.a()]);
            }
            return index > 0 ? Byte.toUnsignedInt(data[index - 1]) : 0;
        }
        return (model.a() * previous + model.b()) & 0xFF;
    }

    /** Hit/miss flag (context: last three outcomes) plus a shared table for non-zero corrections. */
    private static byte[] encodeFlagged(byte[] input, int offset, int length, Model model) {
        int historyBytes = historyBytes(model);
        if (historyBytes > 0 && model.seed() != Byte.toUnsignedInt(input[offset])
                || historyBytes > 1 && model.seed2() != Byte.toUnsignedInt(input[offset + 1])) {
            return null;
        }
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        FrequencyTable[] flags = createTables(FLAG_CONTEXTS, 2);
        FrequencyTable values = new FrequencyTable(SYMBOLS - 1);
        int history = 0;
        int previous = historyBytes > 1 ? model.seed2() : model.seed();
        for (int position = historyBytes; position < length; position++) {
            int predicted = flaggedPrediction(model, input, offset, position, previous);
            int actual = Byte.toUnsignedInt(input[offset + position]);
            int residual = (actual - predicted) & 0xFF;
            int miss = residual == 0 ? 0 : 1;
            encoder.encode(flags[history], miss);
            if (miss == 1) {
                encoder.encode(values, residual - 1);
            }
            history = ((history << 1) | miss) & (FLAG_CONTEXTS - 1);
            previous = actual;
        }
        return encoder.finish();
    }

    private static void decodeFlagged(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual
    ) {
        int historyBytes = historyBytes(model);
        ArithmeticDecoder decoder = new ArithmeticDecoder(residual);
        FrequencyTable[] flags = createTables(FLAG_CONTEXTS, 2);
        FrequencyTable values = new FrequencyTable(SYMBOLS - 1);
        int history = 0;
        int previous = historyBytes > 1 ? model.seed2() : model.seed();
        if (historyBytes > 1) {
            output[offset] = (byte) model.seed();
            output[offset + 1] = (byte) model.seed2();
        } else if (historyBytes == 1) {
            output[offset] = (byte) previous;
        }
        for (int position = historyBytes; position < length; position++) {
            int predicted = flaggedPrediction(model, output, offset, position, previous);
            int miss = decoder.decode(flags[history]);
            int correction = miss == 0 ? 0 : decoder.decode(values) + 1;
            int actual = (predicted + correction) & 0xFF;
            output[offset + position] = (byte) actual;
            history = ((history << 1) | miss) & (FLAG_CONTEXTS - 1);
            previous = actual;
        }
    }

    private static int correctionClass(int residual) {
        int signed = (byte) residual;
        if (signed == 0) {
            return 0;
        }
        if (signed == 1) {
            return 1;
        }
        if (signed == -1) {
            return 2;
        }
        if (signed >= 2 && signed <= 3) {
            return 3;
        }
        if (signed <= -2 && signed >= -3) {
            return 4;
        }
        if (signed >= 4 && signed <= 15) {
            return 5;
        }
        if (signed <= -4 && signed >= -15) {
            return 6;
        }
        return 7;
    }

    /** Shared encoder/decoder state: phase context for PERIOD, previous-correction class otherwise. */
    private static final class ContextualState {
        private final boolean period;
        private final int periodLength;
        private final FrequencyTable[] flags;
        private final FrequencyTable[] values;
        private int history;
        private int previousMiss;
        private int valueClass;

        private ContextualState(Model model) {
            period = model.family() == FAMILY_PERIOD;
            periodLength = period ? model.template().length : 1;
            flags = createTables(period ? periodLength * 2 : FLAG_CONTEXTS, 2);
            values = createTables(period ? 1 : CORRECTION_CLASSES, SYMBOLS - 1);
        }

        private FrequencyTable flagTable(int position) {
            return period ? flags[(position % periodLength) * 2 + previousMiss] : flags[history];
        }

        private FrequencyTable valueTable() {
            return values[period ? 0 : valueClass];
        }

        private void advance(int residual) {
            int miss = residual == 0 ? 0 : 1;
            history = ((history << 1) | miss) & (FLAG_CONTEXTS - 1);
            previousMiss = miss;
            valueClass = correctionClass(residual);
        }
    }

    private static byte[] encodeContextual(byte[] input, int offset, int length, Model model) {
        int historyBytes = historyBytes(model);
        if (historyBytes > 0 && model.seed() != Byte.toUnsignedInt(input[offset])
                || historyBytes > 1 && model.seed2() != Byte.toUnsignedInt(input[offset + 1])) {
            return null;
        }
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        ContextualState state = new ContextualState(model);
        int previous = historyBytes > 1 ? model.seed2() : model.seed();
        for (int position = historyBytes; position < length; position++) {
            int predicted = flaggedPrediction(model, input, offset, position, previous);
            int actual = Byte.toUnsignedInt(input[offset + position]);
            int residual = (actual - predicted) & 0xFF;
            encoder.encode(state.flagTable(position), residual == 0 ? 0 : 1);
            if (residual != 0) {
                encoder.encode(state.valueTable(), residual - 1);
            }
            state.advance(residual);
            previous = actual;
        }
        return encoder.finish();
    }

    private static void decodeContextual(
            byte[] output,
            int offset,
            int length,
            Model model,
            byte[] residual
    ) {
        int historyBytes = historyBytes(model);
        ArithmeticDecoder decoder = new ArithmeticDecoder(residual);
        ContextualState state = new ContextualState(model);
        int previous = historyBytes > 1 ? model.seed2() : model.seed();
        if (historyBytes > 1) {
            output[offset] = (byte) model.seed();
            output[offset + 1] = (byte) model.seed2();
        } else if (historyBytes == 1) {
            output[offset] = (byte) previous;
        }
        for (int position = historyBytes; position < length; position++) {
            int predicted = flaggedPrediction(model, output, offset, position, previous);
            int miss = decoder.decode(state.flagTable(position));
            int correction = miss == 0 ? 0 : decoder.decode(state.valueTable()) + 1;
            int actual = (predicted + correction) & 0xFF;
            output[offset + position] = (byte) actual;
            state.advance(correction);
            previous = actual;
        }
    }

    static FormulaAnalysis analyze(byte[] input, int mapId) throws IOException {
        return analyze(input, mapId, false);
    }

    static FormulaAnalysis analyze(byte[] input, int mapId, boolean generatorAssisted) throws IOException {
        byte[] payload = compress(input, mapId, generatorAssisted);
        SphereFixedGeometry.Geometry geometry = SphereFixedGeometry.geometry(mapId);
        DataInputStream stream = new DataInputStream(new ByteArrayInputStream(payload));
        int blockCount = readVarInt(stream);
        List<FormulaAnalysis.BlockAnalysis> blocks = new ArrayList<>(blockCount);
        int offset = 0;
        for (int index = 0; index < blockCount; index++) {
            int blockStart = stream.available();
            int length = readVarInt(stream);
            int family = stream.readUnsignedByte();
            int beforeParameters = stream.available();
            Model model = readModel(stream, family, length);
            int parameterBytes = beforeParameters - stream.available();
            int residualKind = stream.readUnsignedByte();
            if (isOrbit(family) && residualKind == RESIDUAL_ZERO) {
                stream.readUnsignedByte();
            }
            int residualBytes = 0;
            if (residualKind != RESIDUAL_ZERO) {
                int declaredLength = readVarInt(stream);
                residualBytes = declaredLength;
                stream.skipNBytes(declaredLength);
            }
            int totalBytes = blockStart - stream.available();
            Measurement measurement = measureBlock(input, offset, length, model, geometry);
            List<FormulaAnalysis.CandidateAnalysis> candidates = analyzeCandidates(
                    input, offset, length, geometry, family, residualKind, parameterText(model), generatorAssisted);
            blocks.add(new FormulaAnalysis.BlockAnalysis(
                    index, offset, length, family, familyName(family), residualKind,
                    residualName(residualKind), parameterText(model), parameterBytes, residualBytes, totalBytes,
                    measurement.observations(), measurement.exactPredictions(), measurement.zeroCorrections(),
                    measurement.meanRank(), measurement.entropyBits() / length,
                    measurement.ranks(), measurement.residuals(), measurement.outcomes(), candidates));
            offset += length;
        }
        if (offset != input.length || stream.available() != 0) {
            throw new IOException("Internal formula analysis did not consume the exact payload");
        }
        return new FormulaAnalysis(mapId, input.length, payload.length, blocks);
    }

    private static List<FormulaAnalysis.CandidateAnalysis> analyzeCandidates(
            byte[] input,
            int offset,
            int length,
            SphereFixedGeometry.Geometry geometry,
            int selectedFamily,
            int selectedResidual,
            String selectedParameters,
            boolean generatorAssisted
    ) throws IOException {
        List<Model> models = new ArrayList<>();
        models.add(RANKS);
        models.addAll(fitModels(input, offset, length, geometry, generatorAssisted));
        List<FormulaAnalysis.CandidateAnalysis> candidates = new ArrayList<>(models.size());
        for (Model model : models) {
            byte[] encoded = encodeBlock(input, offset, length, model, geometry, false);
            DataInputStream stream = new DataInputStream(new ByteArrayInputStream(encoded));
            readVarInt(stream);
            int family = stream.readUnsignedByte();
            int beforeParameters = stream.available();
            Model parsed = readModel(stream, family, length);
            int parameterBytes = beforeParameters - stream.available();
            int residualKind = stream.readUnsignedByte();
            if (isOrbit(family) && residualKind == RESIDUAL_ZERO) {
                stream.readUnsignedByte();
            }
            int residualBytes = residualKind == RESIDUAL_ZERO ? 0 : readVarInt(stream);
            boolean selected = family == selectedFamily && residualKind == selectedResidual
                    && parameterText(parsed).equals(selectedParameters);
            candidates.add(new FormulaAnalysis.CandidateAnalysis(
                    family, familyName(family), residualKind, residualName(residualKind),
                    parameterText(parsed), parameterBytes, residualBytes, encoded.length, selected));
        }
        candidates.sort(Comparator.comparingInt(FormulaAnalysis.CandidateAnalysis::totalBytes)
                .thenComparingInt(FormulaAnalysis.CandidateAnalysis::familyId)
                .thenComparingInt(FormulaAnalysis.CandidateAnalysis::residualKind)
                .thenComparing(FormulaAnalysis.CandidateAnalysis::parameters));
        return candidates;
    }

    private static String familyName(int family) {
        return switch (family) {
            case FAMILY_RANKS -> "ranks";
            case FAMILY_ORBIT -> "orbit";
            case FAMILY_LCG8 -> "lcg8";
            case FAMILY_LCG16 -> "lcg16";
            case FAMILY_PERIOD -> "period";
            case FAMILY_LINEAR -> "linear";
            case FAMILY_ORBIT_SHARED -> "orbit-shared";
            case FAMILY_ORBIT_GLOBAL -> "orbit-global";
            case FAMILY_LAG -> "lag";
            case FAMILY_SINE -> "sine";
            case FAMILY_SCENE -> "scene";
            case FAMILY_PI_HELIX -> "pi-helix";
            case FAMILY_PI_HELIX_VARIABLE -> "pi-helix-var";
            case FAMILY_SCENE_DISCOVERY -> "scene-discovery";
            case FAMILY_SCENE_REGIONS -> "scene-regions";
            case FAMILY_SCENE_REGIONS_MIXED -> "scene-regions-mixed";
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> "ar2";
            default -> "unknown-" + family;
        };
    }

    private static String residualName(int residual) {
        return switch (residual) {
            case RESIDUAL_ZERO -> "zero";
            case RESIDUAL_ARITHMETIC -> "arithmetic";
            case RESIDUAL_FLAGGED -> "flagged";
            case RESIDUAL_CONTEXTUAL -> "contextual";
            default -> "unknown-" + residual;
        };
    }

    private static String parameterText(Model model) {
        return switch (model.family()) {
            case FAMILY_RANKS -> "—";
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                int[] q = model.quaternion();
                double norm = Math.sqrt(Arrays.stream(q).asDoubleStream().map(value -> value * value).sum());
                double w = q[0] / norm;
                double angle = Math.toDegrees(2.0 * Math.acos(Math.max(-1.0, Math.min(1.0, w))));
                double axisNorm = Math.sqrt((double) q[1] * q[1] + (double) q[2] * q[2]
                        + (double) q[3] * q[3]);
                String axis = axisNorm == 0.0 ? "—" : String.format(Locale.ROOT, "[%.3f,%.3f,%.3f]",
                        q[1] / axisNorm, q[2] / axisNorm, q[3] / axisNorm);
                yield String.format(Locale.ROOT, "q=%s; angle=%.3f°; axis=%s", Arrays.toString(q), angle, axis);
            }
            case FAMILY_LCG8, FAMILY_LCG16, FAMILY_LINEAR ->
                    "a=" + model.a() + "; b=" + model.b() + "; seed=" + model.seed();
            case FAMILY_PERIOD -> "p=" + model.template().length;
            case FAMILY_LAG -> "lag=" + model.a();
            case FAMILY_SCENE -> SceneFormula.describe(model.template(), model.sceneParameters());
            case FAMILY_PI_HELIX -> PiHelixFormula.describe(model.sceneParameters());
            case FAMILY_PI_HELIX_VARIABLE -> PiHelixFormula.describeVariable(model.sceneParameters());
            case FAMILY_SCENE_DISCOVERY -> SceneDiscoveryFormula.describe(model.sceneParameters());
            case FAMILY_SCENE_REGIONS -> SceneRegionFormula.describe(model.sceneParameters());
            case FAMILY_SCENE_REGIONS_MIXED -> SceneRegionFormula.describeMixed(model.sceneParameters());
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> "a1=" + model.a() + "; a2=" + model.c() + "; b=" + model.b()
                    + "; seeds=" + model.seed() + "," + model.seed2();
            case FAMILY_SINE -> {
                java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(model.template());
                double amplitude = Math.hypot(buffer.getDouble(8), buffer.getDouble(16));
                yield String.format(Locale.ROOT, "c=%.3f; A=%.3f; period=%.3f",
                        buffer.getDouble(0), amplitude, 2.0 * Math.PI / buffer.getDouble(24));
            }
            default -> "—";
        };
    }

    private static Measurement measureBlock(
            byte[] input,
            int offset,
            int length,
            Model model,
            SphereFixedGeometry.Geometry geometry
    ) {
        int[] ranks = new int[SYMBOLS];
        int[] residuals = new int[SYMBOLS];
        byte[] outcomes = new byte[length];
        long observations = 0;
        long exact = 0;
        long zeros = 0;
        long rankSum = 0;
        long rankObservations = 0;

        switch (model.family()) {
            case FAMILY_RANKS -> {
                int[][] orders = copyOrders(geometry.initialOrders());
                int current = -1;
                for (int position = 0; position < length; position++) {
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int rank = current < 0 ? actual
                            : SphereRouteTransform.rankAndPromote(orders[current], actual);
                    ranks[rank]++;
                    rankSum += rank;
                    rankObservations++;
                    observations++;
                    if (rank == 0) {
                        zeros++;
                    }
                    current = actual;
                }
            }
            case FAMILY_ORBIT, FAMILY_ORBIT_SHARED, FAMILY_ORBIT_GLOBAL -> {
                int[][] orders = copyOrders(geometry.initialOrders());
                int current = Byte.toUnsignedInt(input[offset]);
                for (int position = 1; position < length; position++) {
                    int predicted = SphereFixedGeometry.nearest(
                            model.quaternion(), current, geometry.coordinates());
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int rank = SphereRouteTransform.rankAndPromote(orders[predicted], actual);
                    ranks[rank]++;
                    rankSum += rank;
                    rankObservations++;
                    observations++;
                    if (predicted == actual) {
                        exact++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                    if (rank == 0) {
                        zeros++;
                    }
                    current = actual;
                }
            }
            case FAMILY_LCG8 -> {
                int previous = model.seed();
                for (int position = 1; position < length; position++) {
                    int predicted = (model.a() * previous + model.b()) & 0xFF;
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    residuals[residual]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                    previous = actual;
                }
            }
            case FAMILY_LCG16 -> {
                int previous = model.seed();
                for (int position = 2; position < length; position += 2) {
                    int predicted = (model.a() * previous + model.b()) & 0xFFFF;
                    int actual = value(input, offset, position / 2, 16);
                    int residual = (actual - predicted) & 0xFFFF;
                    residuals[residual >>> 8]++;
                    residuals[residual & 0xFF]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = outcomes[position + 1] = 1;
                    } else {
                        outcomes[position] = outcomes[position + 1] = 2;
                    }
                    previous = actual;
                }
            }
            case FAMILY_PERIOD -> {
                byte[] template = model.template();
                for (int position = 0; position < length; position++) {
                    int predicted = Byte.toUnsignedInt(template[position % template.length]);
                    int residual = (Byte.toUnsignedInt(input[offset + position]) - predicted) & 0xFF;
                    residuals[residual]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                }
            }
            case FAMILY_LINEAR -> {
                int previous = model.seed();
                for (int position = 1; position < length; position++) {
                    int predicted = (model.a() * previous + model.b()) & 0xFF;
                    int actual = Byte.toUnsignedInt(input[offset + position]);
                    int residual = (actual - predicted) & 0xFF;
                    residuals[residual]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                    previous = actual;
                }
            }
            case FAMILY_AR2_LEGACY, FAMILY_AR2 -> {
                for (int position = 2; position < length; position++) {
                    int previous = Byte.toUnsignedInt(input[offset + position - 1]);
                    int predicted = flaggedPrediction(model, input, offset, position, previous);
                    int residual = (Byte.toUnsignedInt(input[offset + position]) - predicted) & 0xFF;
                    residuals[residual]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                }
            }
            case FAMILY_LAG, FAMILY_SINE, FAMILY_SCENE, FAMILY_PI_HELIX, FAMILY_PI_HELIX_VARIABLE, FAMILY_SCENE_DISCOVERY, FAMILY_SCENE_REGIONS, FAMILY_SCENE_REGIONS_MIXED -> {
                for (int position = 0; position < length; position++) {
                    int predicted = flaggedPrediction(model, input, offset, position, 0);
                    int residual = (Byte.toUnsignedInt(input[offset + position]) - predicted) & 0xFF;
                    residuals[residual]++;
                    observations++;
                    if (residual == 0) {
                        exact++;
                        zeros++;
                        outcomes[position] = 1;
                    } else {
                        outcomes[position] = 2;
                    }
                }
            }
            default -> throw new IllegalStateException("Unknown formula family");
        }
        int[] histogram = rankObservations > 0 ? ranks : residuals;
        double entropy = entropyBits(histogram);
        double meanRank = rankObservations == 0 ? -1.0 : (double) rankSum / rankObservations;
        return new Measurement(observations, exact, zeros, meanRank, entropy,
                ranks, residuals, outcomes);
    }

    private static double entropyBits(int[] histogram) {
        long total = 0;
        for (int count : histogram) {
            total += count;
        }
        if (total == 0) {
            return 0.0;
        }
        double entropy = 0.0;
        for (int count : histogram) {
            if (count != 0) {
                double probability = (double) count / total;
                entropy -= count * Math.log(probability) / LOG_2;
            }
        }
        return entropy;
    }

    private record Measurement(
            long observations,
            long exactPredictions,
            long zeroCorrections,
            double meanRank,
            double entropyBits,
            int[] ranks,
            int[] residuals,
            byte[] outcomes
    ) {
    }

    private static FrequencyTable[] createTables(int contexts, int symbols) {
        FrequencyTable[] tables = new FrequencyTable[contexts];
        Arrays.setAll(tables, ignored -> new FrequencyTable(symbols));
        return tables;
    }

    private static int[][] copyOrders(int[][] source) {
        int[][] copy = new int[source.length][];
        for (int index = 0; index < source.length; index++) {
            copy[index] = source[index].clone();
        }
        return copy;
    }

    private static double bitCost(FrequencyTable frequencies, int symbol) {
        return -Math.log((double) frequencies.frequency(symbol) / frequencies.total()) / LOG_2;
    }

    private static void writeVarInt(ByteArrayOutputStream output, int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Negative varint");
        }
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            output.write((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.write(remaining);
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
        long value = 0;
        for (int index = 0; index < 5; index++) {
            int next = input.readUnsignedByte();
            value |= (long) (next & 0x7F) << (index * 7);
            if ((next & 0x80) == 0) {
                if (value > Integer.MAX_VALUE) {
                    throw new IOException("Oversized formula varint");
                }
                return (int) value;
            }
        }
        throw new IOException("Oversized formula varint");
    }

    private record Model(
            int family,
            int a,
            int b,
            int seed,
            int[] quaternion,
            byte[] template,
            int c,
            int seed2,
            int[] sceneParameters,
            byte[] generated
    ) {
        private Model(int family, int a, int b, int seed, int[] quaternion, byte[] template,
                      int c, int seed2) {
            this(family, a, b, seed, quaternion, template, c, seed2, null, null);
        }

        private Model(int family, int a, int b, int seed, int[] quaternion, byte[] template) {
            this(family, a, b, seed, quaternion, template, 0, 0);
        }

        private Model {
            quaternion = quaternion == null ? null : quaternion.clone();
            template = template == null ? null : template.clone();
            sceneParameters = sceneParameters == null ? null : sceneParameters.clone();
            generated = generated == null ? null : generated.clone();
        }

        @Override
        public int[] quaternion() {
            return quaternion;
        }

        @Override
        public byte[] template() {
            return template;
        }

        @Override
        public int[] sceneParameters() {
            return sceneParameters == null ? null : sceneParameters.clone();
        }
    }

    private record Residual(byte[] bytes, boolean zero) {
    }

    private record PeriodScore(int period, double correlation, double matchRate) {
        private double score() {
            return correlation + matchRate;
        }
    }

    private record LinearScore(int a, int b, int zeros) {
    }
}
