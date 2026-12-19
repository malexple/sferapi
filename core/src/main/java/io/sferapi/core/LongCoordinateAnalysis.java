package io.sferapi.core;

/** Diagnostics for one raw value represented by 62-bit long-sized spiral coordinates. */
public record LongCoordinateAnalysis(
        int originalBytes,
        int numericBits,
        int coordinateCount,
        int packedCoordinateBytes,
        int storedCoordinateBytes,
        int method
) {
    public int sectorsPerSpiralBits() {
        return LongCoordinateCodec.COORDINATE_BITS;
    }

    public String methodName() {
        return switch (method) {
            case 0 -> "packed-62";
            case 1 -> "deflate-packed-62";
            case 2 -> "byte-aligned";
            case 3 -> "deflate-byte-aligned";
            default -> "unknown-" + method;
        };
    }
}
