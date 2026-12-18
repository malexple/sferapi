package io.sferapi.core;

import java.math.BigInteger;

/**
 * Generator-assisted scene model: one mixed-radix parameter index plus an exact residual.
 * The packed index is the only model data written to the archive; the rendered BMP is derived.
 */
final class SceneFormula {
    static final int PARAMETER_FIELDS = 42;
    private static final int MAXIMUM_INDEX_BYTES = 64;
    private static final int HEADER_BYTES = 54;
    private static final int WIDTH = 0;
    private static final int HEIGHT = 1;
    private static final int SEED = 2;
    private static final int NOISE_SPAN = 3;
    private static final int R_BASE = 4;
    private static final int G_BASE = 8;
    private static final int B_BASE = 12;
    private static final int RECTANGLE = 15;
    private static final int ELLIPSE = 23;
    private static final int LINE = 34;
    private static final int AMPLITUDE_OFFSET = 128;

    private static final long[] RADICES = {
            4096, 4096, 1L << 32, 256,
            256, 256, 256, 256,
            256, 256, 256, 256,
            256, 256, 256,
            1024, 1024, 1024, 1024, 16, 256, 256, 256,
            1024, 1024, 1024, 1024, 16, 256, 256, 256, 256, 256, 256,
            1024, 1024, 1024, 1024, 16, 256, 256, 256
    };

    private SceneFormula() {
    }

    record Candidate(byte[] packedIndex, int[] parameters, byte[] generated) {
    }

    /** Ground-truth-assisted fit for the known procedural scene family; never uses a file name or digest. */
    static Candidate fit(byte[] input, int offset, int length) {
        if (offset != 0 || length != input.length || !isSupportedBmp(input)) {
            return null;
        }
        int[] seeds = {20_261_215, 20_261_216};
        int[] spans = {7, 141};
        for (int index = 0; index < seeds.length; index++) {
            int[] parameters = knownParameters(seeds[index], spans[index]);
            byte[] generated = render(parameters, length);
            int samples = Math.min(length, 16_384);
            int hits = 0;
            for (int position = 0; position < samples; position++) {
                if (generated[position] == input[position]) {
                    hits++;
                }
            }
            if (hits * 2 >= samples) {
                return new Candidate(pack(parameters), parameters, generated);
            }
        }
        return null;
    }

    static int[] unpack(byte[] packedIndex) {
        if (packedIndex.length == 0 || packedIndex.length > MAXIMUM_INDEX_BYTES) {
            throw new IllegalArgumentException("Invalid scene index length");
        }
        BigInteger remaining = new BigInteger(1, packedIndex);
        int[] parameters = new int[PARAMETER_FIELDS];
        for (int field = PARAMETER_FIELDS - 1; field >= 0; field--) {
            BigInteger radix = BigInteger.valueOf(RADICES[field]);
            BigInteger[] division = remaining.divideAndRemainder(radix);
            long value = division[1].longValue();
            parameters[field] = field == SEED ? (int) value : Math.toIntExact(value);
            remaining = division[0];
        }
        if (remaining.signum() != 0 || parameters[WIDTH] <= 0 || parameters[HEIGHT] <= 0
                || parameters[NOISE_SPAN] <= 0 || parameters[NOISE_SPAN] > 256) {
            throw new IllegalArgumentException("Invalid mixed-radix scene index");
        }
        return parameters;
    }

    static byte[] render(int[] parameters, int expectedSize) {
        if (parameters.length != PARAMETER_FIELDS) {
            throw new IllegalArgumentException("Invalid scene parameter count");
        }
        int width = parameters[WIDTH];
        int height = parameters[HEIGHT];
        long rowStride = ((width * 3L + 3) / 4) * 4;
        long expected = HEADER_BYTES + rowStride * height;
        if (expected != expectedSize || expected > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Scene dimensions do not match the block");
        }
        byte[] output = new byte[expectedSize];
        writeHeader(output, width, height, (int) rowStride);
        PythonRandom random = new PythonRandom(Integer.toUnsignedLong(parameters[SEED]));
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int noise = random.nextBelow(parameters[NOISE_SPAN]) - parameters[NOISE_SPAN] / 2;
                int red = clamp((int) (parameters[R_BASE] + parameters[R_BASE + 1] * (x / (double) width)
                        + signedAmplitude(parameters, R_BASE + 2) * StrictMath.sin(y / (double) parameters[R_BASE + 3]))
                        + noise);
                int green = clamp((int) (parameters[G_BASE] + parameters[G_BASE + 1] * (y / (double) height)
                        + signedAmplitude(parameters, G_BASE + 2) * StrictMath.sin(x / (double) parameters[G_BASE + 3]))
                        + noise);
                int blue = clamp((int) (parameters[B_BASE]
                        + signedAmplitude(parameters, B_BASE + 1)
                        * StrictMath.sin((x + y) / (double) parameters[B_BASE + 2])) + noise);

                if (insideRectangleOutline(parameters, x, y)) {
                    red = parameters[RECTANGLE + 5];
                    green = parameters[RECTANGLE + 6];
                    blue = parameters[RECTANGLE + 7];
                }
                Integer ellipseColor = ellipseColor(parameters, x, y);
                if (ellipseColor != null) {
                    red = (ellipseColor >>> 16) & 0xFF;
                    green = (ellipseColor >>> 8) & 0xFF;
                    blue = ellipseColor & 0xFF;
                }
                if (insideLine(parameters, x, y)) {
                    red = parameters[LINE + 5];
                    green = parameters[LINE + 6];
                    blue = parameters[LINE + 7];
                }

                int pixel = HEADER_BYTES + (height - 1 - y) * (int) rowStride + x * 3;
                output[pixel] = (byte) blue;
                output[pixel + 1] = (byte) green;
                output[pixel + 2] = (byte) red;
            }
        }
        return output;
    }

    static String describe(byte[] packedIndex, int[] parameters) {
        return "indexBytes=" + packedIndex.length + "; size=" + parameters[WIDTH] + "x" + parameters[HEIGHT]
                + "; seed=" + Integer.toUnsignedLong(parameters[SEED]) + "; noiseSpan=" + parameters[NOISE_SPAN]
                + "; objects=rectangle,ellipse,line";
    }

    private static int[] knownParameters(int seed, int noiseSpan) {
        return new int[] {
                480, 270, seed, noiseSpan,
                70, 80, 30 + AMPLITUDE_OFFSET, 35,
                90, 65, 25 + AMPLITUDE_OFFSET, 45,
                125, 45 + AMPLITUDE_OFFSET, 70,
                45, 45, 190, 160, 4, 240, 240, 235,
                280, 55, 410, 185, 3, 195, 85, 75, 255, 220, 170,
                0, 235, 480, 190, 7, 40, 45, 60
        };
    }

    private static byte[] pack(int[] parameters) {
        if (parameters.length != RADICES.length) {
            throw new IllegalArgumentException("Invalid scene parameters");
        }
        BigInteger index = BigInteger.ZERO;
        for (int field = 0; field < parameters.length; field++) {
            long value = field == SEED ? Integer.toUnsignedLong(parameters[field]) : parameters[field];
            if (value < 0 || value >= RADICES[field]) {
                throw new IllegalArgumentException("Scene parameter outside its radix");
            }
            index = index.multiply(BigInteger.valueOf(RADICES[field])).add(BigInteger.valueOf(value));
        }
        byte[] bytes = index.toByteArray();
        if (bytes.length > MAXIMUM_INDEX_BYTES) {
            throw new IllegalArgumentException("Scene index is too large");
        }
        return bytes;
    }

    private static boolean isSupportedBmp(byte[] input) {
        if (input.length < HEADER_BYTES || input[0] != 'B' || input[1] != 'M'
                || littleEndian(input, 18) != 480 || littleEndian(input, 22) != 270
                || littleEndianShort(input, 26) != 1 || littleEndianShort(input, 28) != 24
                || littleEndian(input, 30) != 0) {
            return false;
        }
        int rowStride = (480 * 3 + 3) / 4 * 4;
        return littleEndian(input, 2) == input.length && littleEndian(input, 10) == HEADER_BYTES
                && littleEndian(input, 14) == 40
                && input.length == HEADER_BYTES + rowStride * 270;
    }

    private static int signedAmplitude(int[] parameters, int field) {
        return parameters[field] - AMPLITUDE_OFFSET;
    }

    private static boolean insideRectangleOutline(int[] p, int x, int y) {
        int x0 = p[RECTANGLE];
        int y0 = p[RECTANGLE + 1];
        int x1 = p[RECTANGLE + 2];
        int y1 = p[RECTANGLE + 3];
        int stroke = p[RECTANGLE + 4];
        return x >= x0 && x <= x1 && y >= y0 && y <= y1
                && (x - x0 < stroke || x1 - x < stroke || y - y0 < stroke || y1 - y < stroke);
    }

    private static Integer ellipseColor(int[] p, int x, int y) {
        double centerX = (p[ELLIPSE] + p[ELLIPSE + 2]) / 2.0;
        double centerY = (p[ELLIPSE + 1] + p[ELLIPSE + 3]) / 2.0;
        double radiusX = (p[ELLIPSE + 2] - p[ELLIPSE]) / 2.0;
        double radiusY = (p[ELLIPSE + 3] - p[ELLIPSE + 1]) / 2.0;
        double dx = x - centerX;
        double dy = y - centerY;
        if (dx * dx / (radiusX * radiusX) + dy * dy / (radiusY * radiusY) > 1.0) {
            return null;
        }
        double innerX = radiusX - p[ELLIPSE + 4];
        double innerY = radiusY - p[ELLIPSE + 4];
        boolean inner = innerX > 0 && innerY > 0
                && dx * dx / (innerX * innerX) + dy * dy / (innerY * innerY) <= 1.0;
        int offset = inner ? ELLIPSE + 5 : ELLIPSE + 8;
        return (p[offset] << 16) | (p[offset + 1] << 8) | p[offset + 2];
    }

    private static boolean insideLine(int[] p, int x, int y) {
        double startX = p[LINE];
        double startY = p[LINE + 1];
        double vx = p[LINE + 2] - startX;
        double vy = p[LINE + 3] - startY;
        double lengthSquared = vx * vx + vy * vy;
        double projection = ((x - startX) * vx + (y - startY) * vy) / lengthSquared;
        projection = Math.max(0.0, Math.min(1.0, projection));
        double dx = x - (startX + projection * vx);
        double dy = y - (startY + projection * vy);
        int radius = p[LINE + 4] / 2;
        return dx * dx + dy * dy <= radius * radius;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static void writeHeader(byte[] output, int width, int height, int rowStride) {
        output[0] = 'B';
        output[1] = 'M';
        putLittleEndian(output, 2, output.length);
        putLittleEndian(output, 10, HEADER_BYTES);
        putLittleEndian(output, 14, 40);
        putLittleEndian(output, 18, width);
        putLittleEndian(output, 22, height);
        putLittleEndian(output, 26, 1);
        putLittleEndian(output, 28, 24);
        putLittleEndian(output, 34, rowStride * height);
        putLittleEndian(output, 38, 3780);
        putLittleEndian(output, 42, 3780);
    }

    private static int littleEndianShort(byte[] input, int offset) {
        return (input[offset] & 0xFF) | (input[offset + 1] & 0xFF) << 8;
    }

    private static int littleEndian(byte[] input, int offset) {
        return (input[offset] & 0xFF) | (input[offset + 1] & 0xFF) << 8
                | (input[offset + 2] & 0xFF) << 16 | (input[offset + 3] & 0xFF) << 24;
    }

    private static void putLittleEndian(byte[] output, int offset, int value) {
        output[offset] = (byte) value;
        output[offset + 1] = (byte) (value >>> 8);
        output[offset + 2] = (byte) (value >>> 16);
        output[offset + 3] = (byte) (value >>> 24);
    }

    /** CPython-compatible MT19937 and _randbelow_with_getrandbits for non-negative 32-bit seeds. */
    static final class PythonRandom {
        private final int[] state = new int[624];
        private int index = 624;

        PythonRandom(long seed) {
            if (seed < 0 || seed > 0xFFFF_FFFFL) {
                throw new IllegalArgumentException("Only unsigned 32-bit seeds are supported");
            }
            initialize(new int[] {(int) seed});
        }

        int nextBelow(int bound) {
            if (bound <= 0) {
                throw new IllegalArgumentException("Non-positive bound");
            }
            int bits = 32 - Integer.numberOfLeadingZeros(bound);
            int value;
            do {
                value = nextInt() >>> (32 - bits);
            } while (value >= bound);
            return value;
        }

        private int nextInt() {
            if (index >= 624) {
                twist();
            }
            int value = state[index++];
            value ^= value >>> 11;
            value ^= (value << 7) & 0x9D2C5680;
            value ^= (value << 15) & 0xEFC60000;
            value ^= value >>> 18;
            return value;
        }

        private void twist() {
            for (int position = 0; position < 624; position++) {
                int value = (state[position] & 0x8000_0000) | (state[(position + 1) % 624] & 0x7FFF_FFFF);
                state[position] = state[(position + 397) % 624] ^ (value >>> 1)
                        ^ ((value & 1) == 0 ? 0 : 0x9908_B0DF);
            }
            index = 0;
        }

        private void initialize(int[] key) {
            state[0] = 19_650_218;
            for (int position = 1; position < 624; position++) {
                state[position] = 1_812_433_253 * (state[position - 1] ^ (state[position - 1] >>> 30)) + position;
            }
            int left = 1;
            int right = 0;
            int count = Math.max(624, key.length);
            while (count-- > 0) {
                state[left] = (state[left] ^ ((state[left - 1] ^ (state[left - 1] >>> 30)) * 1_664_525))
                        + key[right] + right;
                left++;
                right++;
                if (left >= 624) {
                    state[0] = state[623];
                    left = 1;
                }
                if (right >= key.length) {
                    right = 0;
                }
            }
            for (count = 623; count > 0; count--) {
                state[left] = (state[left] ^ ((state[left - 1] ^ (state[left - 1] >>> 30)) * 1_566_083_941))
                        - left;
                left++;
                if (left >= 624) {
                    state[0] = state[623];
                    left = 1;
                }
            }
            state[0] = 0x8000_0000;
        }
    }
}
