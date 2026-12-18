package io.sferapi.core;

import java.util.List;

/** Read-only description of the actual formula payload and its measured alternatives. */
public record FormulaAnalysis(
        int mapId,
        int inputSize,
        int payloadBytes,
        List<BlockAnalysis> blocks
) {
    public FormulaAnalysis {
        blocks = List.copyOf(blocks);
    }

    public int archiveBytes() {
        return payloadBytes + SparCodec.HEADER_SIZE;
    }

    public long parameterBytes() {
        return blocks.stream().mapToLong(BlockAnalysis::parameterBytes).sum();
    }

    public long residualBytes() {
        return blocks.stream().mapToLong(BlockAnalysis::residualBytes).sum();
    }

    public record BlockAnalysis(
            int index,
            int offset,
            int length,
            int familyId,
            String family,
            int residualKind,
            String residual,
            String parameters,
            int parameterBytes,
            int residualBytes,
            int totalBytes,
            long observations,
            long exactPredictions,
            long zeroCorrections,
            double meanRank,
            double residualEntropyBitsPerByte,
            int[] rankHistogram,
            int[] residualHistogram,
            byte[] predictionOutcomes,
            List<CandidateAnalysis> candidates
    ) {
        public BlockAnalysis {
            rankHistogram = rankHistogram.clone();
            residualHistogram = residualHistogram.clone();
            predictionOutcomes = predictionOutcomes.clone();
            candidates = List.copyOf(candidates);
        }

        @Override
        public int[] rankHistogram() {
            return rankHistogram.clone();
        }

        @Override
        public int[] residualHistogram() {
            return residualHistogram.clone();
        }

        @Override
        public byte[] predictionOutcomes() {
            return predictionOutcomes.clone();
        }

        public double exactPredictionPercent() {
            return observations == 0 ? 0.0 : 100.0 * exactPredictions / observations;
        }

        public double zeroCorrectionPercent() {
            return observations == 0 ? 0.0 : 100.0 * zeroCorrections / observations;
        }
    }

    public record CandidateAnalysis(
            int familyId,
            String family,
            int residualKind,
            String residual,
            String parameters,
            int parameterBytes,
            int residualBytes,
            int totalBytes,
            boolean selected
    ) {
    }
}
