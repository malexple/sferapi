package io.sferapi.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Small checked wrapper around java.util.zip. */
public final class DeflateCodec {
    private DeflateCodec() {
    }

    public static byte[] compress(byte[] input) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(input);
            deflater.finish();
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(32, input.length / 2));
            byte[] buffer = new byte[8192];
            while (!deflater.finished()) {
                int count = deflater.deflate(buffer);
                if (count == 0 && !deflater.finished()) {
                    throw new IllegalStateException("Deflater made no progress");
                }
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        } finally {
            deflater.end();
        }
    }

    public static byte[] decompress(byte[] input, int maximumOutputSize) throws IOException {
        if (maximumOutputSize < 0) {
            throw new IllegalArgumentException("Negative output limit");
        }

        Inflater inflater = new Inflater();
        try {
            inflater.setInput(input);
            ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(maximumOutputSize, 8192));
            byte[] buffer = new byte[8192];
            while (!inflater.finished()) {
                int count;
                try {
                    count = inflater.inflate(buffer);
                } catch (DataFormatException exception) {
                    throw new IOException("Malformed Deflate payload", exception);
                }

                if (count > 0) {
                    if (output.size() > maximumOutputSize - count) {
                        throw new IOException("Inflated payload exceeds the declared size limit");
                    }
                    output.write(buffer, 0, count);
                }
                if (inflater.finished()) {
                    break;
                }
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new IOException("Truncated or unsupported Deflate payload");
                }
                if (count == 0) {
                    throw new IOException("Inflater made no progress");
                }
            }
            return output.toByteArray();
        } finally {
            inflater.end();
        }
    }
}
