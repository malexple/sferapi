package io.sferapi.core;

/** Validated metadata stored in a SPAR archive header. */
public record ArchiveInfo(
        Codec codec,
        int mapId,
        long originalSize,
        long storedSize,
        long crc32c
) {
}
