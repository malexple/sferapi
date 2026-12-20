package io.sferapi.core;

import org.apfloat.Apint;
import org.apfloat.ApintMath;

/** Symbolic spiral/torus scales; C^C is never materialized as an integer. */
final class TorScale {
    static final int SPIRAL_BITS = 62;
    static final String T1_CAPACITY_EXPRESSION = "(2^62)^(2^62)";
    private static final Apint ZERO = new Apint(0);
    private static final Apint ONE = new Apint(1);
    private static final Apint TWO = new Apint(2);
    private static final Apint C = ApintMath.pow(TWO, SPIRAL_BITS);

    private TorScale() {
    }

    static Apint spiralCapacity() {
        return C;
    }

    /** For T1=C^C=(2^62)^C, the binary exponent is only 62*C. */
    static Apint t1BinaryExponent() {
        return C.multiply(new Apint(SPIRAL_BITS));
    }

    static Apint t1CapacityBitLength() {
        return t1BinaryExponent().add(ONE);
    }

    static PowerWindow powerWindow(long exponent, int radius) {
        Apint anchor = ApintMath.pow(TWO, exponent);
        Apint delta = new Apint(radius);
        Apint lower = anchor.subtract(delta);
        if (lower.compareTo(ZERO) < 0) {
            lower = ZERO;
        }
        Apint upper = anchor.add(delta);
        int candidates = upper.subtract(lower).add(ONE).intValue();
        return new PowerWindow(anchor, lower, upper, candidates);
    }

    record PowerWindow(Apint anchor, Apint lower, Apint upper, int candidateCount) {
        boolean contains(Apint value) {
            return value.compareTo(lower) >= 0 && value.compareTo(upper) <= 0;
        }
    }
}
