package io.sferapi.core;

import java.util.Locale;

/** Compression methods supported by SPAR format version 1. */
public enum Codec {
    RAW(0, "raw"),
    DEFLATE(1, "deflate"),
    SPHERE(2, "sphere"),
    SPHERE_CONTEXT(3, "sphere-context"),
    SPHERE_MATCH(4, "sphere-match"),
    SPHERE_MATCH_ADAPTIVE(5, "sphere-match-adaptive"),
    SPHERE_FORMULA(6, "sphere-formula"),
    PI_RECURSIVE(7, "pi-recursive"),
    LONG_COORDINATE(8, "long-coordinate"),
    PI_TOR_WINDOW(9, "pi-tor-window");

    private final int id;
    private final String cliName;

    Codec(int id, String cliName) {
        this.id = id;
        this.cliName = cliName;
    }

    public int id() {
        return id;
    }

    public String cliName() {
        return cliName;
    }

    public static Codec fromId(int id) {
        for (Codec codec : values()) {
            if (codec.id == id) {
                return codec;
            }
        }
        throw new IllegalArgumentException("Unknown SPAR codec id: " + id);
    }

    public static Codec parse(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        for (Codec codec : values()) {
            if (codec.cliName.equals(normalized)) {
                return codec;
            }
        }
        throw new IllegalArgumentException("Unknown codec: " + value);
    }
}
