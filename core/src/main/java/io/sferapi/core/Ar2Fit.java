package io.sferapi.core;

/** Encoder-only least-squares fit for x[n] = a1*x[n-1] + a2*x[n-2] + b. */
final class Ar2Fit {
    private static final int MAXIMUM_SAMPLES = 8192;
    private static final int SCALE = 16_384;
    private static final int MAXIMUM_BIAS = 255 * SCALE;

    private Ar2Fit() {
    }

    /** Returns signed Q14 {a1, a2, b}, or null for a degenerate fit. */
    static int[] fit(byte[] input, int offset, int length) {
        if (length < 24) {
            return null;
        }
        int samples = Math.min(length - 2, MAXIMUM_SAMPLES);
        double[][] normal = new double[3][4];
        for (int sample = 0; sample < samples; sample++) {
            int position = 2 + (samples == 1 ? 0 : (int) ((long) sample * (length - 3) / (samples - 1)));
            double[] row = {
                    Byte.toUnsignedInt(input[offset + position - 1]),
                    Byte.toUnsignedInt(input[offset + position - 2]),
                    1.0
            };
            double target = Byte.toUnsignedInt(input[offset + position]);
            for (int left = 0; left < 3; left++) {
                for (int right = 0; right < 3; right++) {
                    normal[left][right] += row[left] * row[right];
                }
                normal[left][3] += row[left] * target;
            }
        }
        double[] solution = solve(normal);
        if (solution == null) {
            return null;
        }
        for (double value : solution) {
            if (!Double.isFinite(value)) {
                return null;
            }
        }
        int a1 = clampShort(Math.round(solution[0] * SCALE));
        int a2 = clampShort(Math.round(solution[1] * SCALE));
        int bias = refitBias(input, offset, length, samples, (double) a1 / SCALE, (double) a2 / SCALE);
        return new int[] {a1, a2, bias};
    }

    private static int clampShort(long value) {
        return (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
    }

    /** Intercept after coefficient quantisation, mean(x[n] - a1*x[n-1] - a2*x[n-2]) in Q14, up to +/-255. */
    private static int refitBias(byte[] input, int offset, int length, int samples, double a1, double a2) {
        double sum = 0.0;
        for (int sample = 0; sample < samples; sample++) {
            int position = 2 + (samples == 1 ? 0 : (int) ((long) sample * (length - 3) / (samples - 1)));
            sum += Byte.toUnsignedInt(input[offset + position])
                    - a1 * Byte.toUnsignedInt(input[offset + position - 1])
                    - a2 * Byte.toUnsignedInt(input[offset + position - 2]);
        }
        long scaled = Math.round(sum / samples * SCALE);
        return (int) Math.max(-MAXIMUM_BIAS, Math.min(MAXIMUM_BIAS, scaled));
    }

    /** Harmonic errors-in-variables candidate: a1=2*cos(omega), a2=-1. */
    static int[] fitHarmonic(byte[] input, int offset, int length) {
        if (length < 24) {
            return null;
        }
        int samples = Math.min(length - 1, MAXIMUM_SAMPLES);
        double mean = 0.0;
        for (int sample = 0; sample < samples; sample++) {
            int position = 1 + (samples == 1 ? 0 : (int) ((long) sample * (length - 2) / (samples - 1)));
            mean += Byte.toUnsignedInt(input[offset + position]);
        }
        mean /= samples;
        double covariance = 0.0;
        double variance = 0.0;
        for (int sample = 0; sample < samples; sample++) {
            int position = 1 + (samples == 1 ? 0 : (int) ((long) sample * (length - 2) / (samples - 1)));
            double current = Byte.toUnsignedInt(input[offset + position]) - mean;
            double previous = Byte.toUnsignedInt(input[offset + position - 1]) - mean;
            covariance += current * previous;
            variance += previous * previous;
        }
        if (variance == 0.0) {
            return null;
        }
        double correlation = Math.max(-1.0, Math.min(1.0, covariance / variance));
        int a1 = (int) Math.max(Short.MIN_VALUE,
                Math.min(Short.MAX_VALUE, Math.round(2.0 * correlation * SCALE)));

        // Recompute the intercept after coefficient quantization, with a2 fixed to -1.
        double quantizedA1 = (double) a1 / SCALE;
        double bias = 0.0;
        int residualSamples = Math.min(length - 2, MAXIMUM_SAMPLES);
        for (int sample = 0; sample < residualSamples; sample++) {
            int position = 2 + (residualSamples == 1 ? 0
                    : (int) ((long) sample * (length - 3) / (residualSamples - 1)));
            bias += Byte.toUnsignedInt(input[offset + position])
                    - quantizedA1 * Byte.toUnsignedInt(input[offset + position - 1])
                    + Byte.toUnsignedInt(input[offset + position - 2]);
        }
        bias /= residualSamples;
        int quantizedBias = (int) Math.max(-MAXIMUM_BIAS,
                Math.min(MAXIMUM_BIAS, Math.round(bias * SCALE)));
        return new int[] {a1, -SCALE, quantizedBias};
    }

    private static double[] solve(double[][] augmented) {
        for (int column = 0; column < 3; column++) {
            int pivot = column;
            for (int row = column + 1; row < 3; row++) {
                if (Math.abs(augmented[row][column]) > Math.abs(augmented[pivot][column])) {
                    pivot = row;
                }
            }
            double rowScale = 0.0;
            for (int index = 0; index < 3; index++) {
                rowScale = Math.max(rowScale, Math.abs(augmented[pivot][index]));
            }
            if (Math.abs(augmented[pivot][column]) <= 1.0e-10 * Math.max(1.0, rowScale)) {
                return null;
            }
            double[] temporary = augmented[column];
            augmented[column] = augmented[pivot];
            augmented[pivot] = temporary;

            double divisor = augmented[column][column];
            for (int index = column; index < 4; index++) {
                augmented[column][index] /= divisor;
            }
            for (int row = 0; row < 3; row++) {
                if (row == column) {
                    continue;
                }
                double factor = augmented[row][column];
                for (int index = column; index < 4; index++) {
                    augmented[row][index] -= factor * augmented[column][index];
                }
            }
        }
        return new double[] {augmented[0][3], augmented[1][3], augmented[2][3]};
    }
}
