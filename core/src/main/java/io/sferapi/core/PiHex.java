package io.sferapi.core;

/**
 * Generates short hexadecimal slices of the fractional part of pi with the BBP formula.
 * This is a deterministic map generator, not a source of free compression.
 */
public final class PiHex {
    private PiHex() {
    }

    public static String hexDigits(int offset, int count) {
        if (offset < 0 || count < 0) {
            throw new IllegalArgumentException("Offset and count must be non-negative");
        }

        double fraction = 4.0 * series(1, offset)
                - 2.0 * series(4, offset)
                - series(5, offset)
                - series(6, offset);
        fraction -= Math.floor(fraction);
        if (fraction < 0.0) {
            fraction += 1.0;
        }

        StringBuilder result = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            fraction *= 16.0;
            int digit = (int) Math.floor(fraction);
            result.append(Character.forDigit(digit, 16));
            fraction -= digit;
        }
        return result.toString().toUpperCase();
    }

    public static long seed32(int offset) {
        return Long.parseLong(hexDigits(offset, 8), 16);
    }

    private static double series(int j, int n) {
        double sum = 0.0;
        for (int k = 0; k <= n; k++) {
            int denominator = 8 * k + j;
            sum += (double) modularPower(16, n - k, denominator) / denominator;
            sum -= Math.floor(sum);
        }

        for (int k = n + 1; k <= n + 32; k++) {
            double term = Math.pow(16.0, n - k) / (8.0 * k + j);
            if (term < 1.0e-12) {
                break;
            }
            sum += term;
            sum -= Math.floor(sum);
        }
        return sum - Math.floor(sum);
    }

    private static long modularPower(long base, int exponent, int modulus) {
        long result = 1L % modulus;
        long factor = base % modulus;
        int remaining = exponent;
        while (remaining > 0) {
            if ((remaining & 1) != 0) {
                result = (result * factor) % modulus;
            }
            factor = (factor * factor) % modulus;
            remaining >>>= 1;
        }
        return result;
    }
}
