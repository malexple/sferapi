package io.sferapi.core;

/** Resource bounds and chunking for the experimental recursive pi-index codec. */
public record PiRecursiveOptions(
        int chunkSize,
        int searchLimit,
        int maxDepth,
        int sectors
) {
    public static final int MAX_SEARCH_LIMIT = 4095;
    public static final int MAX_CHUNK_SIZE = 1_048_576;

    public PiRecursiveOptions {
        if (chunkSize <= 0 || chunkSize > MAX_CHUNK_SIZE) {
            throw new IllegalArgumentException("Chunk size must be in range 1.." + MAX_CHUNK_SIZE);
        }
        if (searchLimit <= 0 || searchLimit > MAX_SEARCH_LIMIT) {
            throw new IllegalArgumentException("Search limit must be in range 1.." + MAX_SEARCH_LIMIT);
        }
        if (maxDepth < 0 || maxDepth > 15) {
            throw new IllegalArgumentException("Maximum recursion depth must be in range 0..15");
        }
        if (sectors < 2 || sectors > 360) {
            throw new IllegalArgumentException("Sectors must be in range 2..360");
        }
    }

    public static PiRecursiveOptions defaults() {
        return new PiRecursiveOptions(1024, 256, 2, 360);
    }
}
