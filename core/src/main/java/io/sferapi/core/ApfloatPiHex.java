package io.sferapi.core;

import org.apfloat.Apfloat;
import org.apfloat.ApfloatMath;
import org.apfloat.Apint;
import org.apfloat.ApintMath;

import java.math.BigInteger;

/**
 * Arbitrary-index BBP slice using Apfloat modular powers and fixed-point hexadecimal arithmetic.
 * The caller must still bound the O(offset) number of BBP series terms.
 */
final class ApfloatPiHex {
    private static final int RADIX = 16;
    private static final int TAIL_TERMS = 48;
    private static final Apint ZERO = new Apint(0, RADIX);
    private static final Apint SIXTEEN_INT = new Apint(16, RADIX);

    private ApfloatPiHex() {
    }

    static String hexDigits(Apint offset, int count, int maxOffset) {
        if (offset.compareTo(ZERO) < 0 || count < 0 || maxOffset < 0) {
            throw new IllegalArgumentException("Offset, count and work bound must be non-negative");
        }
        if (offset.radix() != RADIX) {
            offset = new Apint(offset.toBigInteger(), RADIX);
        }
        if (offset.compareTo(new Apint(maxOffset, RADIX)) > 0) {
            throw new IllegalArgumentException("BBP index " + offset
                    + " exceeds the explicit O(index) work bound " + maxOffset);
        }
        if (count == 0) {
            return "";
        }

        long precision = Math.max(80, count + 64L);
        Apfloat one = new Apfloat(BigInteger.ONE, precision, RADIX);
        Apfloat sixteen = new Apfloat(BigInteger.valueOf(16), precision, RADIX);
        int n = offset.intValue();

        Apfloat fraction = new Apfloat(BigInteger.valueOf(4), precision, RADIX)
                .multiply(series(1, offset, n, precision, one, sixteen))
                .subtract(new Apfloat(BigInteger.valueOf(2), precision, RADIX)
                        .multiply(series(4, offset, n, precision, one, sixteen)))
                .subtract(series(5, offset, n, precision, one, sixteen))
                .subtract(series(6, offset, n, precision, one, sixteen))
                .frac();
        if (fraction.signum() < 0) {
            fraction = fraction.add(one);
        }

        StringBuilder result = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            fraction = ApfloatMath.scale(fraction, 1);
            Apint digit = fraction.floor();
            int value = digit.intValue();
            if (value < 0 || value >= RADIX) {
                throw new IllegalStateException("BBP fixed-point digit escaped hexadecimal range");
            }
            result.append(Character.forDigit(value, RADIX));
            fraction = fraction.subtract(digit);
        }
        return result.toString().toUpperCase();
    }

    private static Apfloat series(
            int j,
            Apint offset,
            int n,
            long precision,
            Apfloat one,
            Apfloat sixteen
    ) {
        Apfloat sum = new Apfloat(BigInteger.ZERO, precision, RADIX);
        for (int k = 0; k <= n; k++) {
            Apint denominator = new Apint(8L * k + j, RADIX);
            Apint exponent = offset.subtract(new Apint(k, RADIX));
            Apint numerator = ApintMath.modPow(SIXTEEN_INT, exponent, denominator);
            Apfloat term = new Apfloat(numerator.toBigInteger(), precision, RADIX)
                    .divide(new Apfloat(denominator.toBigInteger(), precision, RADIX));
            sum = sum.add(term).frac();
        }

        Apfloat tailBase = one;
        for (int distance = 1; distance <= TAIL_TERMS; distance++) {
            tailBase = tailBase.divide(sixteen);
            Apint denominator = offset.add(new Apint(distance, RADIX))
                    .multiply(new Apint(8, RADIX))
                    .add(new Apint(j, RADIX));
            Apfloat term = tailBase.divide(new Apfloat(denominator.toBigInteger(), precision, RADIX));
            sum = sum.add(term).frac();
        }
        return sum.frac();
    }
}
