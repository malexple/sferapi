package io.sferapi.core;

/**
 * Modelled cost of the adaptive match coder split by component, in ideal arithmetic-coding bits.
 * {@code literalAfterMatchBits} is a subset of {@code literalBits} and is not added twice.
 */
public record CostBreakdown(
        long originalSize,
        long payloadBytes,
        long literalCount,
        long literalsAfterMatch,
        long matchCount,
        long repMatchCount,
        long shortMatchCount,
        long matchedBytes,
        double decisionBits,
        double literalBits,
        double literalAfterMatchBits,
        double sourceBits,
        double distanceBits,
        double lengthBits,
        long contextObservations,
        long contextHits,
        double contextActualBits,
        double contextEstimatedBits
) {
    public double totalBits() {
        return decisionBits + literalBits + sourceBits + distanceBits + lengthBits;
    }
}