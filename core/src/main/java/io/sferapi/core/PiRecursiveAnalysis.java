package io.sferapi.core;

import java.util.List;

/** Parsed chunk list of one logical file stored by codec ID 7. */
public record PiRecursiveAnalysis(
        int chunkSize,
        int searchLimit,
        int maxDepth,
        int sectors,
        List<Chunk> chunks
) {
    public PiRecursiveAnalysis {
        chunks = List.copyOf(chunks);
    }

    public record Chunk(
            int index,
            int originalBytes,
            int payloadBytes,
            int method,
            int depth,
            long crc32c
    ) {
        public String methodName() {
            return switch (method) {
                case 0 -> "raw";
                case 1 -> "pi-index";
                case 2 -> "recursive";
                default -> "unknown-" + method;
            };
        }
    }
}
