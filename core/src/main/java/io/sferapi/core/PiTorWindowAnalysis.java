package io.sferapi.core;

/** Parsed signature and coordinate window stored by experimental codec ID 9. */
public record PiTorWindowAnalysis(
        int originalBytes,
        long anchorExponent,
        int radius,
        int candidateCount,
        String leftPi,
        String centerPi,
        String rightPi,
        int collisionRank,
        int payloadBytes,
        int bbpWorkBound
) {
    public String spiralCapacity() {
        return "2^" + TorScale.SPIRAL_BITS;
    }

    public String t1Capacity() {
        return TorScale.T1_CAPACITY_EXPRESSION;
    }

    public String anchor() {
        return "2^" + anchorExponent;
    }
}
