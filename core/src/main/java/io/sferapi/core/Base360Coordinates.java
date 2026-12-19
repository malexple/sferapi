package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Hierarchical base-360-style coordinates; the default has 360 sectors per level. */
final class Base360Coordinates {
    private final int sectors;

    Base360Coordinates(int sectors) {
        if (sectors < 2 || sectors > 360) {
            throw new IllegalArgumentException("Sectors must be in range 2..360");
        }
        this.sectors = sectors;
    }

    int[] coordinates(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("Index must be non-negative");
        }
        List<Integer> reversed = new ArrayList<>();
        int remaining = index;
        do {
            reversed.add(remaining % sectors);
            remaining /= sectors;
        } while (remaining != 0);
        int[] result = new int[reversed.size()];
        for (int position = 0; position < result.length; position++) {
            result[position] = reversed.get(reversed.size() - 1 - position);
        }
        return result;
    }

    byte[] encode(int index) {
        int[] coordinates = coordinates(index);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            PiRecursiveCodec.writeVarInt(output, coordinates.length);
            for (int coordinate : coordinates) {
                output.writeShort(coordinate);
            }
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory coordinate write failed", exception);
        }
    }

    int decode(byte[] encoded, int maximumExclusive) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(encoded));
        int count = PiRecursiveCodec.readVarInt(input);
        if (count <= 0 || count > 8 || encoded.length > 32) {
            throw new IOException("Invalid hierarchical coordinate count");
        }
        long value = 0;
        for (int index = 0; index < count; index++) {
            int coordinate = input.readUnsignedShort();
            if (coordinate >= sectors || value >= maximumExclusive
                    || index == 0 && count > 1 && coordinate == 0) {
                throw new IOException("Invalid hierarchical coordinate");
            }
            value = value * sectors + coordinate;
            if (value >= maximumExclusive && index < count - 1) {
                throw new IOException("Hierarchical coordinate exceeds the search domain");
            }
        }
        if (input.available() != 0 || value >= maximumExclusive) {
            throw new IOException("Invalid hierarchical coordinate payload");
        }
        return (int) value;
    }

    static int[] coordinatesForTest(int index, int sectors) {
        return new Base360Coordinates(sectors).coordinates(index);
    }
}
