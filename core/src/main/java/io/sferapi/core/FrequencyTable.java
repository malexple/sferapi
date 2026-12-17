package io.sferapi.core;

import java.util.Arrays;

/** Adaptive symbol distribution backed by a Fenwick tree. */
final class FrequencyTable {
    private static final int INCREMENT = 8;
    private static final int MAXIMUM_TOTAL = 32_768;

    private final int symbols;
    private final boolean adaptive;
    private final int[] frequencies;
    private final int[] tree;
    private final int increment;
    private int total;

    FrequencyTable(int symbols) {
        this(symbols, true);
    }

    FrequencyTable(int symbols, int increment) {
        this(symbols, true, increment);
    }

    FrequencyTable(FrequencyTable source) {
        this.symbols = source.symbols;
        this.adaptive = source.adaptive;
        this.frequencies = source.frequencies.clone();
        this.tree = source.tree.clone();
        this.increment = source.increment;
        this.total = source.total;
    }

    FrequencyTable(int symbols, boolean adaptive) {
        this(symbols, adaptive, INCREMENT);
    }

    private FrequencyTable(int symbols, boolean adaptive, int increment) {
        if (increment <= 0 || increment > MAXIMUM_TOTAL) {
            throw new IllegalArgumentException("Invalid frequency increment");
        }
        this.symbols = symbols;
        this.adaptive = adaptive;
        this.increment = increment;
        this.frequencies = new int[symbols];
        this.tree = new int[symbols + 1];
        Arrays.fill(frequencies, 1);
        rebuild();
    }

    int total() {
        return total;
    }

    int cumulative(int symbol) {
        int sum = 0;
        for (int index = symbol; index > 0; index -= index & -index) {
            sum += tree[index];
        }
        return sum;
    }

    int frequency(int symbol) {
        return frequencies[symbol];
    }

    int find(int target) {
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

    void update(int symbol) {
        if (!adaptive) {
            return;
        }
        if (total + increment > MAXIMUM_TOTAL) {
            rescale();
        }
        frequencies[symbol] += increment;
        total += increment;
        for (int index = symbol + 1; index <= symbols; index += index & -index) {
            tree[index] += increment;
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
