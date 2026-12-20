package io.sferapi.core;

/** Coordinate window and resource bounds for the explicit Apfloat inverse-BBP experiment. */
public record PiTorWindowOptions(long anchorExponent, int radius) {
    public static final int MAX_INPUT_BYTES = 1_048_576;
    public static final long MAX_ANCHOR_EXPONENT = MAX_INPUT_BYTES * 8L;
    public static final int MAX_RADIUS = 1024;
    public static final int MAX_BBP_OFFSET = 4096;

    public PiTorWindowOptions {
        if (anchorExponent < 1 || anchorExponent > MAX_ANCHOR_EXPONENT) {
            throw new IllegalArgumentException("Anchor exponent must be in range 1.." + MAX_ANCHOR_EXPONENT);
        }
        if (radius < 0 || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("Window radius must be in range 0.." + MAX_RADIUS);
        }
    }

    public static PiTorWindowOptions defaults() {
        return new PiTorWindowOptions(50, 10);
    }
}
