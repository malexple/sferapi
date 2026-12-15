package io.sferapi.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Experimental arithmetic coding of sphere ranks with current-vertex contexts. */
final class SphereContextCodec {
    private static final int CONTEXTS = SphereRouteTransform.SYMBOL_COUNT + 1;
    private static final int INITIAL_CONTEXT = SphereRouteTransform.SYMBOL_COUNT;
    private static final int MINIMUM_MATCH = 4;

    private SphereContextCodec() {
    }

    static byte[] compressMatches(byte[] input, int mapId) {
        byte[] best = compress(input, mapId, true, MatchPolicy.FIXED, false, null);
        byte[] adaptive = compress(input, mapId, true, MatchPolicy.ADAPTIVE_LAZY, false, null);
        if (adaptive.length < best.length) {
            best = adaptive;
        }
        byte[] optimal = compress(input, mapId, true, MatchPolicy.WINDOW_OPTIMAL, false, null);
        if (optimal.length < best.length) {
            best = optimal;
        }
        return best;
    }

    static byte[] compressMatchesWindow(byte[] input, int mapId) {
        return compress(input, mapId, true, MatchPolicy.WINDOW_OPTIMAL, false, null);
    }

    static byte[] compressMatchesAdaptive(byte[] input, int mapId) {
        return compress(input, mapId, true, MatchPolicy.WINDOW_OPTIMAL, true, null);
    }

    static CostBreakdown analyzeAdaptive(byte[] input, int mapId) {
        CostCollector stats = new CostCollector();
        stats.analyzer = new ContextRankAnalyzer(input);
        byte[] payload = compress(input, mapId, true, MatchPolicy.WINDOW_OPTIMAL, true, stats);
        return stats.toBreakdown(input.length, payload.length);
    }

    static byte[] decompress(byte[] input, int mapId, int originalSize) throws IOException {
        return decompress(input, mapId, originalSize, false, false);
    }

    static byte[] decompressMatches(byte[] input, int mapId, int originalSize) throws IOException {
        return decompress(input, mapId, originalSize, true, false);
    }

    static byte[] decompressMatchesAdaptive(byte[] input, int mapId, int originalSize) throws IOException {
        return decompress(input, mapId, originalSize, true, true);
    }

    static byte[] compress(byte[] input, int mapId) {
        return compress(input, mapId, false, null, false, null);
    }

    private static byte[] compress(
            byte[] input,
            int mapId,
            boolean allowMatches,
            MatchPolicy matchPolicy,
            boolean adaptiveMatchCoding,
            CostCollector stats
    ) {
        if (input.length == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] ranks = createTables(SphereRouteTransform.SYMBOL_COUNT);
        FrequencyTable[] decisions = allowMatches ? createTables(2) : null;
        MatchCoder matchCoder = allowMatches && adaptiveMatchCoding ? new MatchCoder() : null;
        MatchFinder matchFinder = allowMatches ? new MatchFinder(input, matchPolicy, matchCoder) : null;
        ArithmeticEncoder encoder = new ArithmeticEncoder();
        int current = -1;
        int position = 0;
        boolean afterMatch = false;
        ParseWindow window = null;

        while (position < input.length) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            Match match = null;
            if (allowMatches && matchPolicy == MatchPolicy.WINDOW_OPTIMAL) {
                if (window == null || position >= window.end()) {
                    window = matchFinder.planWindow(position, current, orders, ranks, decisions);
                }
                match = window.matches()[position - window.start()];
                if (match != null && position + match.length() == window.end()) {
                    match = matchFinder.extend(position, match);
                }
            } else if (allowMatches) {
                match = matchFinder.find(position, current, orders, ranks, decisions);
            }
            if (match != null && matchPolicy == MatchPolicy.ADAPTIVE_LAZY && matchFinder.preferNext(
                    position, current, orders, ranks, decisions, match)) {
                match = null;
            }
            if (match == null && matchCoder != null && matchPolicy == MatchPolicy.WINDOW_OPTIMAL) {
                match = matchFinder.findRep(position, current, orders, ranks, decisions, window);
            }
            if (match != null) {
                if (stats != null) {
                    stats.decisionBits += MatchFinder.bitCost(decisions[context], 1);
                    if (matchCoder != null) {
                        matchCoder.account(stats, match.distance(), match.length(), position);
                    }
                }
                encoder.encode(decisions[context], 1);
                if (matchCoder != null) {
                    matchCoder.encode(encoder, match.distance(), match.length());
                } else {
                    encoder.encodeGamma(match.distance());
                    encoder.encodeGamma(match.length() - MINIMUM_MATCH + 1);
                }
                for (int offset = 0; offset < match.length(); offset++) {
                    int target = Byte.toUnsignedInt(input[position + offset]);
                    current = advance(current, target, orders);
                }
                if (matchPolicy != MatchPolicy.WINDOW_OPTIMAL) {
                    matchFinder.insert(position, match.length());
                }
                position += match.length();
                if (matchPolicy == MatchPolicy.WINDOW_OPTIMAL) {
                    matchFinder.ensureInserted(position);
                }
                afterMatch = true;
                continue;
            }

            int target = Byte.toUnsignedInt(input[position]);
            if (allowMatches) {
                if (stats != null) {
                    stats.decisionBits += MatchFinder.bitCost(decisions[context], 0);
                }
                encoder.encode(decisions[context], 0);
                if (matchPolicy != MatchPolicy.WINDOW_OPTIMAL) {
                    matchFinder.insert(position);
                }
            }
            int rank = current < 0
                    ? target
                    : SphereRouteTransform.rankAndPromote(orders[current], target);
            if (stats != null) {
                double bits = MatchFinder.bitCost(ranks[context], rank);
                stats.literalBits += bits;
                stats.literalCount++;
                if (afterMatch) {
                    stats.literalAfterMatchBits += bits;
                    stats.literalsAfterMatch++;
                }
            }
            afterMatch = false;
            encoder.encode(ranks[context], rank);
            current = target;
            position++;
        }
        return encoder.finish();
    }

    private static byte[] decompress(
            byte[] input,
            int mapId,
            int originalSize,
            boolean allowMatches,
            boolean adaptiveMatchCoding
    ) throws IOException {
        if (originalSize == 0) {
            return new byte[0];
        }

        int[][] orders = SphereRouteTransform.initialOrders(mapId);
        FrequencyTable[] ranks = createTables(SphereRouteTransform.SYMBOL_COUNT);
        FrequencyTable[] decisions = allowMatches ? createTables(2) : null;
        MatchCoder matchCoder = allowMatches && adaptiveMatchCoding ? new MatchCoder() : null;
        ArithmeticDecoder decoder = new ArithmeticDecoder(input);
        byte[] output = new byte[originalSize];
        int current = -1;
        int position = 0;

        while (position < originalSize) {
            int context = current < 0 ? INITIAL_CONTEXT : current;
            if (allowMatches && decoder.decode(decisions[context]) == 1) {
                long decodedDistance;
                long decodedLength;
                if (matchCoder != null) {
                    long[] pair = matchCoder.decode(decoder);
                    decodedDistance = pair[0];
                    decodedLength = pair[1];
                } else {
                    decodedDistance = decoder.decodeGamma();
                    decodedLength = decoder.decodeGamma() + MINIMUM_MATCH - 1L;
                }
                if (decodedDistance > position || decodedLength > originalSize - position) {
                    throw new IOException("Sphere match exceeds the restored output");
                }
                int distance = (int) decodedDistance;
                int length = (int) decodedLength;
                for (int offset = 0; offset < length; offset++) {
                    int target = Byte.toUnsignedInt(output[position - distance]);
                    output[position++] = (byte) target;
                    current = advance(current, target, orders);
                }
                continue;
            }

            int rank = decoder.decode(ranks[context]);
            int target;
            if (current < 0) {
                target = rank;
            } else {
                target = orders[current][rank];
                SphereRouteTransform.promote(orders[current], rank);
            }
            output[position++] = (byte) target;
            current = target;
        }
        return output;
    }

    private static int advance(int current, int target, int[][] orders) {
        if (current >= 0) {
            SphereRouteTransform.rankAndPromote(orders[current], target);
        }
        return target;
    }

    private static FrequencyTable[] createTables(int symbols) {
        FrequencyTable[] tables = new FrequencyTable[CONTEXTS];
        Arrays.setAll(tables, ignored -> new FrequencyTable(symbols));
        return tables;
    }

    private record Match(int distance, int length, double saving) {
    }

    private record Candidate(int distance, int length) {
    }

    private record ParseWindow(int start, int end, Match[] matches) {
    }

    private enum MatchPolicy {
        FIXED,
        ADAPTIVE_LAZY,
        WINDOW_OPTIMAL
    }

    private static final class CostCollector {
        private long literalCount;
        private long literalsAfterMatch;
        private long matchCount;
        private long repMatchCount;
        private long shortMatchCount;
        private long matchedBytes;
        private double decisionBits;
        private double literalBits;
        private double literalAfterMatchBits;
        private double sourceBits;
        private double distanceBits;
        private double lengthBits;
        private ContextRankAnalyzer analyzer;

        private CostBreakdown toBreakdown(long originalSize, long payloadBytes) {
            return new CostBreakdown(originalSize, payloadBytes, literalCount, literalsAfterMatch,
                    matchCount, repMatchCount, shortMatchCount, matchedBytes,
                    decisionBits, literalBits, literalAfterMatchBits, sourceBits, distanceBits, lengthBits,
                    analyzer == null ? 0 : analyzer.observations,
                    analyzer == null ? 0 : analyzer.hits,
                    analyzer == null ? 0.0 : analyzer.actualBits,
                    analyzer == null ? 0.0 : analyzer.estimatedBits);
        }
    }

    /** Offline estimate: cost of a distance as a rank among earlier positions with the same context. */
    private static final class ContextRankAnalyzer {
        private static final int CONTEXT = 3;
        private static final int MAXIMUM_DEPTH = 256;
        private static final int MISS = 9;

        private final byte[] input;
        private final int[] heads = new int[65_536];
        private final int[] previous;
        private final FrequencyTable table = new FrequencyTable(MISS + 1);
        private int inserted = CONTEXT;
        private long observations;
        private long hits;
        private double actualBits;
        private double estimatedBits;

        private ContextRankAnalyzer(byte[] input) {
            this.input = input;
            this.previous = new int[input.length];
            Arrays.fill(heads, -1);
        }

        private int hash(int position) {
            int value = 0;
            for (int offset = 1; offset <= CONTEXT; offset++) {
                value = value * 0x2F0B4C27 + Byte.toUnsignedInt(input[position - offset]) + 1;
            }
            return (value * 0x9E3779B1) >>> 16;
        }

        private void insertUpTo(int position) {
            while (inserted < position) {
                int hash = hash(inserted);
                previous[inserted] = heads[hash];
                heads[hash] = inserted;
                inserted++;
            }
        }

        private boolean sameContext(int left, int right) {
            for (int offset = 1; offset <= CONTEXT; offset++) {
                if (input[left - offset] != input[right - offset]) {
                    return false;
                }
            }
            return true;
        }

        private boolean sameRun(int source, int position, int length) {
            for (int offset = 0; offset < length; offset++) {
                if (input[source + offset] != input[position + offset]) {
                    return false;
                }
            }
            return true;
        }

        private void observe(int position, int length, double actualDistanceBits) {
            observations++;
            actualBits += actualDistanceBits;
            int found = -1;
            if (position >= CONTEXT) {
                insertUpTo(position);
                int rank = 0;
                for (int candidate = heads[hash(position)];
                     candidate >= 0 && rank < MAXIMUM_DEPTH;
                     candidate = previous[candidate]) {
                    if (!sameContext(candidate, position)) {
                        continue;
                    }
                    if (sameRun(candidate, position, length)) {
                        found = rank;
                        break;
                    }
                    rank++;
                }
            }
            if (found >= 0) {
                int symbol = MatchCoder.bucket(found + 1);
                estimatedBits += MatchFinder.bitCost(table, symbol) + symbol;
                table.update(symbol);
                hits++;
            } else {
                estimatedBits += MatchFinder.bitCost(table, MISS) + actualDistanceBits;
                table.update(MISS);
            }
        }
    }

    /** Bounded hash-chain search with an adaptive estimate of the RANK alternative. */
    private static final class MatchFinder {
        private static final int HASH_SIZE = 65_536;
        private static final int MAXIMUM_CANDIDATES = 16;
        private static final int COST_PROBE_LIMIT = 128;
        private static final int WINDOW_SIZE = 64;
        private static final double LOG_2 = Math.log(2.0);

        private final byte[] input;
        private final MatchPolicy policy;
        private final MatchCoder matchCoder;
        private final int[] heads = new int[HASH_SIZE];
        private final int[] previous;
        private int nextInsert;

        private MatchFinder(byte[] input, MatchPolicy policy, MatchCoder matchCoder) {
            this.input = input;
            this.policy = policy;
            this.matchCoder = matchCoder;
            this.previous = new int[input.length];
            Arrays.fill(heads, -1);
            Arrays.fill(previous, -1);
        }

        /** Estimated bits for distance and length, without the match/literal decision flag. */
        private double matchBits(int distance, int length) {
            if (matchCoder != null) {
                return matchCoder.cost(distance, length);
            }
            return gammaBits(distance) + gammaBits(length - MINIMUM_MATCH + 1);
        }

        private Match find(
                int position,
                int current,
                int[][] orders,
                FrequencyTable[] ranks,
                FrequencyTable[] decisions
        ) {
            if (position + MINIMUM_MATCH > input.length) {
                return null;
            }
            int hash = hash(position);
            Match best = null;
            double bestSaving = 0.0;
            int candidate = heads[hash];
            for (int depth = 0; candidate >= 0 && depth < MAXIMUM_CANDIDATES; depth++) {
                if (matchesAt(position, candidate)) {
                    int length = MINIMUM_MATCH;
                    while (position + length < input.length
                            && input[candidate + length] == input[position + length]) {
                        length++;
                    }
                    int distance = position - candidate;
                    double matchCost;
                    double rankCost;
                    if (policy == MatchPolicy.FIXED) {
                        matchCost = 1 + gammaBits(distance) + gammaBits(length - MINIMUM_MATCH + 1);
                        rankCost = length * 4.0;
                    } else {
                        int context = current < 0 ? INITIAL_CONTEXT : current;
                        matchCost = bitCost(decisions[context], 1) + matchBits(distance, length);
                        rankCost = rankCost(position, length, current, orders, ranks, decisions);
                    }
                    double saving = rankCost - matchCost;
                    if (saving > bestSaving) {
                        bestSaving = saving;
                        best = new Match(distance, length, saving);
                    }
                }
                candidate = previous[candidate];
            }
            return best;
        }

        private ParseWindow planWindow(
                int start,
                int current,
                int[][] orders,
                FrequencyTable[] ranks,
                FrequencyTable[] decisions
        ) {
            int end = Math.min(input.length, start + WINDOW_SIZE);
            int size = end - start;
            Candidate[][] candidates = new Candidate[size][];
            double[] rankCosts = new double[size];
            double[] matchDecisionCosts = new double[size];
            int[][] changedOrders = new int[SphereRouteTransform.SYMBOL_COUNT][];
            int simulatedCurrent = current;

            for (int offset = 0; offset < size; offset++) {
                int position = start + offset;
                int context = simulatedCurrent < 0 ? INITIAL_CONTEXT : simulatedCurrent;
                int target = Byte.toUnsignedInt(input[position]);
                int rank;
                if (simulatedCurrent < 0) {
                    rank = target;
                } else {
                    int[] order = changedOrders[simulatedCurrent];
                    if (order == null) {
                        order = orders[simulatedCurrent].clone();
                        changedOrders[simulatedCurrent] = order;
                    }
                    rank = SphereRouteTransform.rankAndPromote(order, target);
                }
                rankCosts[offset] = bitCost(decisions[context], 0) + bitCost(ranks[context], rank);
                matchDecisionCosts[offset] = bitCost(decisions[context], 1);
                simulatedCurrent = target;

                List<Candidate> found = new ArrayList<>();
                if (position + MINIMUM_MATCH <= end) {
                    int candidate = heads[hash(position)];
                    for (int depth = 0; candidate >= 0 && depth < MAXIMUM_CANDIDATES; depth++) {
                        if (matchesAt(position, candidate)) {
                            int length = MINIMUM_MATCH;
                            while (position + length < end
                                    && input[candidate + length] == input[position + length]) {
                                length++;
                            }
                            found.add(new Candidate(position - candidate, length));
                        }
                        candidate = previous[candidate];
                    }
                }
                candidates[offset] = found.toArray(Candidate[]::new);
                insert(position);
            }

            double[] costs = new double[size + 1];
            int[] choiceLengths = new int[size];
            int[] choiceDistances = new int[size];
            for (int offset = size - 1; offset >= 0; offset--) {
                costs[offset] = rankCosts[offset] + costs[offset + 1];
                choiceLengths[offset] = 1;
                for (Candidate candidate : candidates[offset]) {
                    int maxLength = candidate.length();
                    int length = MINIMUM_MATCH;
                    while (true) {
                        double alternative = matchDecisionCosts[offset]
                                + matchBits(candidate.distance(), length)
                                + costs[offset + length];
                        if (alternative < costs[offset]) {
                            costs[offset] = alternative;
                            choiceLengths[offset] = length;
                            choiceDistances[offset] = candidate.distance();
                        }
                        if (length >= maxLength) {
                            break;
                        }
                        length = Math.min(nextSampledLength(length), maxLength);
                    }
                }
            }

            Match[] matches = new Match[size];
            int offset = 0;
            while (offset < size) {
                int length = choiceLengths[offset];
                if (length >= MINIMUM_MATCH) {
                    matches[offset] = new Match(choiceDistances[offset], length, 0.0);
                }
                offset += length;
            }
            return new ParseWindow(start, end, matches);
        }

        private boolean preferNext(
                int position,
                int current,
                int[][] orders,
                FrequencyTable[] ranks,
                FrequencyTable[] decisions,
                Match match
        ) {
            if (position + 1 + MINIMUM_MATCH > input.length) {
                return false;
            }
            Match next = find(position + 1, current, orders, ranks, decisions);
            return next != null
                    && next.length() > match.length()
                    && next.saving() > match.saving() + rankCost(position, 1, current, orders, ranks, decisions);
        }

        private double rankCost(
                int position,
                int length,
                int current,
                int[][] orders,
                FrequencyTable[] ranks,
                FrequencyTable[] decisions
        ) {
            int probeLength = Math.min(length, COST_PROBE_LIMIT);
            int[][] changedOrders = new int[SphereRouteTransform.SYMBOL_COUNT][];
            FrequencyTable[] changedRanks = new FrequencyTable[CONTEXTS];
            FrequencyTable[] changedDecisions = new FrequencyTable[CONTEXTS];
            int simulatedCurrent = current;
            double cost = 0.0;
            for (int offset = 0; offset < probeLength; offset++) {
                int context = simulatedCurrent < 0 ? INITIAL_CONTEXT : simulatedCurrent;
                int target = Byte.toUnsignedInt(input[position + offset]);
                FrequencyTable decision = changedDecisions[context];
                if (decision == null) {
                    decision = new FrequencyTable(decisions[context]);
                    changedDecisions[context] = decision;
                }
                cost += bitCost(decision, 0);
                decision.update(0);
                int rank;
                if (simulatedCurrent < 0) {
                    rank = target;
                } else {
                    int[] order = changedOrders[simulatedCurrent];
                    if (order == null) {
                        order = orders[simulatedCurrent].clone();
                        changedOrders[simulatedCurrent] = order;
                    }
                    rank = SphereRouteTransform.rankAndPromote(order, target);
                }
                FrequencyTable rankFrequencies = changedRanks[context];
                if (rankFrequencies == null) {
                    rankFrequencies = new FrequencyTable(ranks[context]);
                    changedRanks[context] = rankFrequencies;
                }
                cost += bitCost(rankFrequencies, rank);
                rankFrequencies.update(rank);
                simulatedCurrent = target;
            }
            return cost * length / probeLength;
        }

        private static double bitCost(FrequencyTable frequencies, int symbol) {
            return -Math.log((double) frequencies.frequency(symbol) / frequencies.total()) / LOG_2;
        }

        private void insert(int position) {
            insert(position, 1);
        }

        private void insert(int position, int length) {
            nextInsert = Math.max(nextInsert, position + length);
            for (int offset = 0; offset < length; offset++) {
                int current = position + offset;
                if (current + MINIMUM_MATCH > input.length) {
                    continue;
                }
                int hash = hash(current);
                previous[current] = heads[hash];
                heads[hash] = current;
            }
        }

        private int hash(int position) {
            int value = (Byte.toUnsignedInt(input[position]) << 24)
                    | (Byte.toUnsignedInt(input[position + 1]) << 16)
                    | (Byte.toUnsignedInt(input[position + 2]) << 8)
                    | Byte.toUnsignedInt(input[position + 3]);
            return (value * 0x9E3779B1) >>> 16;
        }

        private boolean matchesAt(int position, int candidate) {
            for (int offset = 0; offset < MINIMUM_MATCH; offset++) {
                if (input[position + offset] != input[candidate + offset]) {
                    return false;
                }
            }
            return true;
        }

        private static int gammaBits(int value) {
            return 2 * (31 - Integer.numberOfLeadingZeros(value)) + 1;
        }

        /** Extends a window-limited match to its true length; the distance stays the same. */
        private Match extend(int position, Match match) {
            int length = match.length();
            int source = position - match.distance();
            while (position + length < input.length && input[source + length] == input[position + length]) {
                length++;
            }
            return length == match.length() ? match : new Match(match.distance(), length, match.saving());
        }

        /** Bucket edges are the only lengths whose cost differs, so sample them after a short dense prefix. */
        private static int nextSampledLength(int length) {
            if (length < MINIMUM_MATCH + 15) {
                return length + 1;
            }
            int value = length - MINIMUM_MATCH + 1;
            int edge = (Integer.highestOneBit(value) << 1) - 1;
            int nextValue = value < edge ? edge : (edge << 1) + 1;
            return nextValue + MINIMUM_MATCH - 1;
        }

        private void ensureInserted(int upTo) {
            if (upTo > nextInsert) {
                insert(nextInsert, upTo - nextInsert);
            }
        }

        /** Greedy repeat-distance match from two bytes, judged against the live coder state. */
        private Match findRep(
                int position,
                int current,
                int[][] orders,
                FrequencyTable[] ranks,
                FrequencyTable[] decisions,
                ParseWindow window
        ) {
            if (matchCoder == null) {
                return null;
            }
            int context = current < 0 ? INITIAL_CONTEXT : current;
            Match best = null;
            double bestSaving = 0.0;
            for (int index = 0; index < MatchCoder.REPS; index++) {
                int distance = matchCoder.rep(index);
                if (distance <= 0 || distance > position) {
                    continue;
                }
                int source = position - distance;
                int length = 0;
                while (position + length < input.length && input[source + length] == input[position + length]) {
                    length++;
                }
                for (int step = 1; step < length && position + step < window.end(); step++) {
                    if (window.matches()[position + step - window.start()] != null) {
                        length = step;
                        break;
                    }
                }
                if (length < MatchCoder.REP_MINIMUM_MATCH) {
                    continue;
                }
                double matchCost = bitCost(decisions[context], 1) + matchCoder.cost(distance, length);
                double rankCost = rankCost(position, length, current, orders, ranks, decisions);
                double saving = rankCost - matchCost;
                if (saving > bestSaving) {
                    bestSaving = saving;
                    best = new Match(distance, length, saving);
                }
            }
            return best;
        }
    }

    /** Adaptive symbol distribution backed by a Fenwick tree. */
    private static final class FrequencyTable {
        private static final int INCREMENT = 8;
        private static final int MAXIMUM_TOTAL = 32_768;

        private final int symbols;
        private final boolean adaptive;
        private final int[] frequencies;
        private final int[] tree;
        private int total;

        private FrequencyTable(int symbols) {
            this(symbols, true);
        }

        private FrequencyTable(FrequencyTable source) {
            this.symbols = source.symbols;
            this.adaptive = source.adaptive;
            this.frequencies = source.frequencies.clone();
            this.tree = source.tree.clone();
            this.total = source.total;
        }

        private FrequencyTable(int symbols, boolean adaptive) {
            this.symbols = symbols;
            this.adaptive = adaptive;
            this.frequencies = new int[symbols];
            this.tree = new int[symbols + 1];
            Arrays.fill(frequencies, 1);
            rebuild();
        }

        private int total() {
            return total;
        }

        private int cumulative(int symbol) {
            int sum = 0;
            for (int index = symbol; index > 0; index -= index & -index) {
                sum += tree[index];
            }
            return sum;
        }

        private int frequency(int symbol) {
            return frequencies[symbol];
        }

        private int find(int target) {
            int index = 0;
            int remaining = target;
            for (int step = Integer.highestOneBit(symbols); step > 0; step >>>= 1) {
                int next = index + step;
                if (next <= symbols && tree[next] <= remaining) {
                    index = next;
                    remaining -= tree[next];
                }
            }
            return index;
        }

        private void update(int symbol) {
            if (!adaptive) {
                return;
            }
            if (total + INCREMENT > MAXIMUM_TOTAL) {
                rescale();
            }
            frequencies[symbol] += INCREMENT;
            total += INCREMENT;
            for (int index = symbol + 1; index <= symbols; index += index & -index) {
                tree[index] += INCREMENT;
            }
        }

        private void rescale() {
            for (int symbol = 0; symbol < symbols; symbol++) {
                frequencies[symbol] = (frequencies[symbol] + 1) >>> 1;
            }
            rebuild();
        }

        private void rebuild() {
            Arrays.fill(tree, 0);
            total = 0;
            for (int symbol = 0; symbol < symbols; symbol++) {
                tree[symbol + 1] = frequencies[symbol];
                total += frequencies[symbol];
            }
            for (int index = 1; index <= symbols; index++) {
                int parent = index + (index & -index);
                if (parent <= symbols) {
                    tree[parent] += tree[index];
                }
            }
        }
    }

    private static final class ArithmeticEncoder {
        private static final long MASK = 0xFFFFFFFFL;
        private static final long HALF = 0x80000000L;
        private static final long QUARTER = 0x40000000L;
        private static final long THREE_QUARTERS = 0xC0000000L;

        private final BitOutput output = new BitOutput();
        private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
        private long low;
        private long high = MASK;
        private int pending;

        private void encode(FrequencyTable frequencies, int symbol) {
            long total = frequencies.total();
            long cumulative = frequencies.cumulative(symbol);
            long range = high - low + 1;
            long oldLow = low;
            long newHigh = oldLow + range * (cumulative + frequencies.frequency(symbol)) / total - 1;
            low = oldLow + range * cumulative / total;
            high = newHigh;
            frequencies.update(symbol);
            normalize();
        }

        private void encodeGamma(int value) {
            if (value <= 0) {
                throw new IllegalArgumentException("Elias gamma requires a positive integer");
            }
            int highestBit = 31 - Integer.numberOfLeadingZeros(value);
            for (int bit = 0; bit < highestBit; bit++) {
                encode(uniformBinary, 0);
            }
            for (int bit = highestBit; bit >= 0; bit--) {
                encode(uniformBinary, (value >>> bit) & 1);
            }
        }

        private void normalize() {
            while (true) {
                if (high < HALF) {
                    emit(0);
                } else if (low >= HALF) {
                    emit(1);
                    low -= HALF;
                    high -= HALF;
                } else if (low >= QUARTER && high < THREE_QUARTERS) {
                    pending++;
                    low -= QUARTER;
                    high -= QUARTER;
                } else {
                    break;
                }
                low = (low << 1) & MASK;
                high = ((high << 1) | 1) & MASK;
            }
        }

        private void emit(int bit) {
            output.write(bit);
            while (pending > 0) {
                output.write(1 - bit);
                pending--;
            }
        }

        private byte[] finish() {
            pending++;
            emit(low < QUARTER ? 0 : 1);
            return output.finish();
        }
    }

    private static final class ArithmeticDecoder {
        private static final long MASK = 0xFFFFFFFFL;
        private static final long HALF = 0x80000000L;
        private static final long QUARTER = 0x40000000L;
        private static final long THREE_QUARTERS = 0xC0000000L;

        private final BitInput input;
        private final FrequencyTable uniformBinary = new FrequencyTable(2, false);
        private long low;
        private long high = MASK;
        private long code;

        private ArithmeticDecoder(byte[] input) {
            this.input = new BitInput(input);
            for (int bit = 0; bit < 32; bit++) {
                code = (code << 1) | this.input.read();
            }
        }

        private int decode(FrequencyTable frequencies) {
            long total = frequencies.total();
            long range = high - low + 1;
            long scaled = ((code - low + 1) * total - 1) / range;
            int symbol = frequencies.find(Math.toIntExact(scaled));
            long cumulative = frequencies.cumulative(symbol);
            long oldLow = low;
            long newHigh = oldLow + range * (cumulative + frequencies.frequency(symbol)) / total - 1;
            low = oldLow + range * cumulative / total;
            high = newHigh;
            frequencies.update(symbol);
            normalize();
            return symbol;
        }

        private long decodeGamma() throws IOException {
            int leadingZeros = 0;
            while (decode(uniformBinary) == 0) {
                leadingZeros++;
                if (leadingZeros > 30) {
                    throw new IOException("Oversized Elias gamma value in sphere match");
                }
            }
            long value = 1;
            for (int bit = 0; bit < leadingZeros; bit++) {
                value = (value << 1) | decode(uniformBinary);
            }
            return value;
        }

        private void normalize() {
            while (true) {
                if (high < HALF) {
                    // No subtraction: both ends are already in the lower half.
                } else if (low >= HALF) {
                    low -= HALF;
                    high -= HALF;
                    code -= HALF;
                } else if (low >= QUARTER && high < THREE_QUARTERS) {
                    low -= QUARTER;
                    high -= QUARTER;
                    code -= QUARTER;
                } else {
                    break;
                }
                low = (low << 1) & MASK;
                high = ((high << 1) | 1) & MASK;
                code = ((code << 1) & MASK) | input.read();
            }
        }
    }

    private static final class BitOutput {
        private final ByteArrayOutputStream output = new ByteArrayOutputStream();
        private int bits;
        private int used;

        private void write(int bit) {
            bits = (bits << 1) | bit;
            used++;
            if (used == 8) {
                output.write(bits);
                bits = 0;
                used = 0;
            }
        }

        private byte[] finish() {
            if (used != 0) {
                output.write(bits << (8 - used));
            }
            return output.toByteArray();
        }
    }

    private static final class BitInput {
        private final byte[] input;
        private int position;
        private int bits;
        private int remaining;

        private BitInput(byte[] input) {
            this.input = input;
        }

        private int read() {
            if (remaining == 0) {
                bits = position < input.length ? Byte.toUnsignedInt(input[position++]) : 0;
                remaining = 8;
            }
            int bit = bits >>> 7;
            bits = (bits << 1) & 0xFF;
            remaining--;
            return bit;
        }
    }

    /** Adaptive match distance/length coding with a 4-entry repeat-distance cache. */
    /** Adaptive match distance/length coding with a 4-entry repeat-distance cache. */
    private static final class MatchCoder {
        private static final int REPS = 4;
        private static final int REP_MINIMUM_MATCH = 2;
        private static final int LENGTH_DIRECT = 256;
        private static final int LENGTH_CONTEXTS = 8;
        private final int[] reps = new int[REPS];
        private final FrequencyTable source = new FrequencyTable(REPS + 1);
        private final FrequencyTable distanceBucket = new FrequencyTable(32);
        private final FrequencyTable[][] lengthDirect = new FrequencyTable[2][LENGTH_CONTEXTS];
        private final FrequencyTable lengthEscape = new FrequencyTable(32);
        private final FrequencyTable uniform = new FrequencyTable(2, false);
        private int previousLengthContext;

        private MatchCoder() {
            for (FrequencyTable[] row : lengthDirect) {
                Arrays.setAll(row, ignored -> new FrequencyTable(LENGTH_DIRECT + 1));
            }
        }

        private static int bucket(int value) {
            return 31 - Integer.numberOfLeadingZeros(value);
        }

        private int repIndex(int distance) {
            for (int i = 0; i < REPS; i++) {
                if (reps[i] == distance) {
                    return i;
                }
            }
            return -1;
        }

        private FrequencyTable lengthTable(int rep) {
            return lengthDirect[rep >= 0 ? 1 : 0][previousLengthContext];
        }

        private double lengthCost(int rep, int lengthValue) {
            FrequencyTable table = lengthTable(rep);
            if (lengthValue <= LENGTH_DIRECT) {
                return MatchFinder.bitCost(table, lengthValue - 1);
            }
            int excess = lengthValue - LENGTH_DIRECT;
            return MatchFinder.bitCost(table, LENGTH_DIRECT)
                    + MatchFinder.bitCost(lengthEscape, bucket(excess)) + bucket(excess);
        }

        /** Estimated bits for a match, without the match/literal decision flag. */
        private double cost(int distance, int length) {
            int rep = repIndex(distance);
            double bits = rep >= 0
                    ? MatchFinder.bitCost(source, rep)
                    : MatchFinder.bitCost(source, REPS)
                    + MatchFinder.bitCost(distanceBucket, bucket(distance)) + bucket(distance);
            return bits + lengthCost(rep, lengthValue(rep, length));
        }

        private void account(CostCollector stats, int distance, int length, int position) {
            int rep = repIndex(distance);
            stats.sourceBits += MatchFinder.bitCost(source, rep >= 0 ? rep : REPS);
            if (rep >= 0) {
                stats.repMatchCount++;
            } else {
                double bits = MatchFinder.bitCost(distanceBucket, bucket(distance)) + bucket(distance);
                stats.distanceBits += bits;
                if (stats.analyzer != null) {
                    stats.analyzer.observe(position, length, bits);
                }
            }
            stats.lengthBits += lengthCost(rep, lengthValue(rep, length));
            stats.matchCount++;
            stats.matchedBytes += length;
            if (length < MINIMUM_MATCH) {
                stats.shortMatchCount++;
            }
        }

        private void encode(ArithmeticEncoder encoder, int distance, int length) {
            int rep = repIndex(distance);
            if (rep < 0 && length < MINIMUM_MATCH) {
                throw new IllegalStateException("New-distance match is shorter than the minimum");
            }
            encoder.encode(source, rep >= 0 ? rep : REPS);
            if (rep < 0) {
                writeNumber(encoder, distanceBucket, distance);
            }
            writeLength(encoder, rep, lengthValue(rep, length));
            touch(rep, distance);
        }

        private long[] decode(ArithmeticDecoder decoder) throws IOException {
            int symbol = decoder.decode(source);
            int rep = symbol < REPS ? symbol : -1;
            long distance = rep >= 0 ? reps[rep] : readNumber(decoder, distanceBucket);
            if (distance <= 0 || distance > Integer.MAX_VALUE) {
                throw new IOException("Invalid match distance");
            }
            long lengthValue = readLength(decoder, rep);
            long length = lengthValue + (rep >= 0 ? REP_MINIMUM_MATCH : MINIMUM_MATCH) - 1L;
            touch(rep, (int) distance);
            return new long[] {distance, length};
        }

        private void writeLength(ArithmeticEncoder encoder, int rep, int lengthValue) {
            FrequencyTable table = lengthTable(rep);
            if (lengthValue <= LENGTH_DIRECT) {
                encoder.encode(table, lengthValue - 1);
            } else {
                encoder.encode(table, LENGTH_DIRECT);
                writeNumber(encoder, lengthEscape, lengthValue - LENGTH_DIRECT);
            }
            previousLengthContext = Math.min(bucket(lengthValue), LENGTH_CONTEXTS - 1);
        }

        private long readLength(ArithmeticDecoder decoder, int rep) throws IOException {
            FrequencyTable table = lengthTable(rep);
            int symbol = decoder.decode(table);
            long value = symbol < LENGTH_DIRECT
                    ? symbol + 1L
                    : LENGTH_DIRECT + readNumber(decoder, lengthEscape);
            previousLengthContext = Math.min(bucket((int) Math.min(value, Integer.MAX_VALUE)),
                    LENGTH_CONTEXTS - 1);
            return value;
        }

        private void writeNumber(ArithmeticEncoder encoder, FrequencyTable table, int value) {
            int bucket = bucket(value);
            encoder.encode(table, bucket);
            for (int bit = bucket - 1; bit >= 0; bit--) {
                encoder.encode(uniform, (value >>> bit) & 1);
            }
        }

        private long readNumber(ArithmeticDecoder decoder, FrequencyTable table) throws IOException {
            int bucket = decoder.decode(table);
            if (bucket > 30) {
                throw new IOException("Invalid match number");
            }
            long value = 1L << bucket;
            for (int bit = bucket - 1; bit >= 0; bit--) {
                value |= (long) decoder.decode(uniform) << bit;
            }
            return value;
        }

        private void touch(int rep, int distance) {
            int last = rep >= 0 ? rep : REPS - 1;
            System.arraycopy(reps, 0, reps, 1, last);
            reps[0] = distance;
        }

        private int rep(int index) {
            return reps[index];
        }

        private static int lengthValue(int rep, int length) {
            return rep >= 0 ? length - REP_MINIMUM_MATCH + 1 : length - MINIMUM_MATCH + 1;
        }
    }
}