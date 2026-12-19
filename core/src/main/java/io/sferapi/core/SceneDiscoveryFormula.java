package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/** Automatically discovered robust harmonic background plus simple constant-colour shapes. */
final class SceneDiscoveryFormula {
    private static final int HEADER_BYTES = 54;
    private static final int COEFFICIENT_SCALE = 256;
    private static final int COEFFICIENTS = 8;
    private static final int MAXIMUM_SHAPES = 6;
    private static final int SAMPLE_STEP = 6;
    private static final int[] DENOMINATORS = {20, 35, 45, 70, 100, 140, 200, 280};

    private SceneDiscoveryFormula() {
    }

    record Candidate(byte[] serialized, int[] parameters, byte[] generated) {
    }

    record Restored(int[] parameters, byte[] generated) {
    }

    static Candidate fit(byte[] input, int offset, int length) {
        Bmp bmp = Bmp.parse(input);
        if (bmp == null || offset != 0 || length != input.length || length > 2_000_000) {
            return null;
        }
        Channel[] channels = new Channel[3];
        for (int channel = 0; channel < 3; channel++) {
            channels[channel] = fitChannel(bmp, channel);
        }
        Definition definition = new Definition(bmp, channels, new ArrayList<>());
        byte[] generated = render(definition);
        discoverShapes(bmp, definition, generated);
        generated = render(definition);
        byte[] serialized = serialize(definition);
        int[] summary = summary(definition);
        return new Candidate(serialized, summary, generated);
    }

    static Restored restore(byte[] serialized, int expectedSize) throws IOException {
        Definition definition = parse(serialized);
        byte[] generated = render(definition);
        if (generated.length != expectedSize) {
            throw new IOException("Discovered scene dimensions do not match the block");
        }
        return new Restored(summary(definition), generated);
    }

    private static int[] summary(Definition definition) {
        Channel[] channels = definition.channels;
        return new int[] {definition.bmp.width, definition.bmp.height, definition.shapes.size(),
                channels[0].mode, channels[0].denominator, channels[1].mode, channels[1].denominator,
                channels[2].mode, channels[2].denominator};
    }

    static String describe(int[] parameters) {
        return "size=" + parameters[0] + "x" + parameters[1] + "; shapes=" + parameters[2]
                + "; modes=" + parameters[3] + "," + parameters[5] + "," + parameters[7]
                + "; periods=" + parameters[4] + "," + parameters[6] + "," + parameters[8];
    }

    private static Channel fitChannel(Bmp bmp, int channel) {
        List<Integer> sampleX = new ArrayList<>();
        List<Integer> sampleY = new ArrayList<>();
        List<Double> targets = new ArrayList<>();
        for (int y = 0; y < bmp.height; y += SAMPLE_STEP) {
            for (int x = 0; x < bmp.width; x += SAMPLE_STEP) {
                sampleX.add(x);
                sampleY.add(y);
                targets.add((double) bmp.channel(x, y, channel));
            }
        }
        Channel best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (int mode = 0; mode <= 4; mode++) {
            int[] denominators = mode == 0 ? new int[] {0} : DENOMINATORS;
            for (int denominator : denominators) {
                double[] coefficients = robustFit(bmp, channel, mode, denominator, sampleX, sampleY, targets);
                if (coefficients == null) {
                    continue;
                }
                double score = 0.0;
                for (int sample = 0; sample < targets.size(); sample++) {
                    double error = evaluate(coefficients, mode, denominator, bmp.width, bmp.height,
                            sampleX.get(sample), sampleY.get(sample)) - targets.get(sample);
                    score += Math.min(100.0, error * error);
                }
                score /= targets.size();
                if (score < bestScore) {
                    bestScore = score;
                    best = new Channel(mode, denominator, quantize(coefficients));
                }
            }
        }
        return best == null ? new Channel(0, 0, new int[COEFFICIENTS]) : best;
    }

    private static double[] robustFit(Bmp bmp, int channel, int mode, int denominator,
                                      List<Integer> xs, List<Integer> ys, List<Double> targets) {
        int features = mode == 0 ? 6 : COEFFICIENTS;
        boolean[] keep = new boolean[targets.size()];
        Arrays.fill(keep, true);
        double[] solution = null;
        double[] errors = new double[targets.size()];
        for (int iteration = 0; iteration < 3; iteration++) {
            double[][] normal = new double[features][features + 1];
            for (int sample = 0; sample < targets.size(); sample++) {
                if (!keep[sample]) {
                    continue;
                }
                double[] row = features(mode, denominator, bmp.width, bmp.height,
                        xs.get(sample), ys.get(sample));
                for (int left = 0; left < features; left++) {
                    for (int right = 0; right < features; right++) {
                        normal[left][right] += row[left] * row[right];
                    }
                    normal[left][features] += row[left] * targets.get(sample);
                }
            }
            solution = solve(normal);
            if (solution == null) {
                return null;
            }
            for (int sample = 0; sample < targets.size(); sample++) {
                double prediction = 0.0;
                double[] row = features(mode, denominator, bmp.width, bmp.height,
                        xs.get(sample), ys.get(sample));
                for (int feature = 0; feature < features; feature++) {
                    prediction += row[feature] * solution[feature];
                }
                errors[sample] = Math.abs(prediction - targets.get(sample));
            }
            double[] sorted = errors.clone();
            Arrays.sort(sorted);
            double threshold = Math.max(1.0, sorted[(int) (sorted.length * 0.68)]);
            for (int sample = 0; sample < keep.length; sample++) {
                keep[sample] = errors[sample] <= threshold;
            }
        }
        return solution;
    }

    private static int[] quantize(double[] coefficients) {
        int[] result = new int[COEFFICIENTS];
        for (int index = 0; index < coefficients.length; index++) {
            double scaled = Math.round(coefficients[index] * COEFFICIENT_SCALE);
            result[index] = (int) Math.max(-16_777_216, Math.min(16_777_215, scaled));
        }
        return result;
    }

    private static double evaluate(int[] coefficients, int mode, int denominator,
                                   int width, int height, int x, int y) {
        double[] features = features(mode, denominator, width, height, x, y);
        double value = 0.0;
        for (int index = 0; index < features.length; index++) {
            value += coefficients[index] * features[index] / COEFFICIENT_SCALE;
        }
        return value;
    }

    private static double evaluate(double[] coefficients, int mode, int denominator,
                                   int width, int height, int x, int y) {
        double[] features = features(mode, denominator, width, height, x, y);
        double value = 0.0;
        for (int index = 0; index < coefficients.length; index++) {
            value += coefficients[index] * features[index];
        }
        return value;
    }

    private static double[] features(int mode, int denominator, int width, int height, int x, int y) {
        double xn = x / (double) width;
        double yn = y / (double) height;
        double[] result = {1.0, xn, yn, xn * xn, xn * yn, yn * yn, 0.0, 0.0};
        if (mode != 0) {
            double phase = switch (mode) {
                case 1 -> x / (double) denominator;
                case 2 -> y / (double) denominator;
                case 3 -> (x + y) / (double) denominator;
                case 4 -> (x - y) / (double) denominator;
                default -> 0.0;
            };
            result[6] = StrictMath.sin(phase);
            result[7] = StrictMath.cos(phase);
        }
        return result;
    }

    private static double[] solve(double[][] augmented) {
        int size = augmented.length;
        for (int column = 0; column < size; column++) {
            int pivot = column;
            for (int row = column + 1; row < size; row++) {
                if (Math.abs(augmented[row][column]) > Math.abs(augmented[pivot][column])) {
                    pivot = row;
                }
            }
            if (Math.abs(augmented[pivot][column]) < 1.0e-9) {
                return null;
            }
            double[] temporary = augmented[column];
            augmented[column] = augmented[pivot];
            augmented[pivot] = temporary;
            double divisor = augmented[column][column];
            for (int entry = column; entry <= size; entry++) {
                augmented[column][entry] /= divisor;
            }
            for (int row = 0; row < size; row++) {
                if (row == column) {
                    continue;
                }
                double factor = augmented[row][column];
                for (int entry = column; entry <= size; entry++) {
                    augmented[row][entry] -= factor * augmented[column][entry];
                }
            }
        }
        double[] result = new double[size];
        for (int index = 0; index < size; index++) {
            result[index] = augmented[index][size];
            if (!Double.isFinite(result[index]) || Math.abs(result[index]) > 1.0e7) {
                return null;
            }
        }
        return result;
    }

    private static void discoverShapes(Bmp bmp, Definition definition, byte[] generated) {
        HashMap<Integer, Integer> frequencies = new HashMap<>();
        for (int y = 0; y < bmp.height; y++) {
            for (int x = 0; x < bmp.width; x++) {
                frequencies.merge(bmp.color(x, y), 1, Integer::sum);
            }
        }
        List<Integer> colors = new ArrayList<>(frequencies.keySet());
        colors.removeIf(color -> frequencies.get(color) < 64);
        colors.sort(Comparator.comparingInt((Integer color) -> frequencies.get(color)).reversed());
        List<Shape> candidates = new ArrayList<>();
        for (Integer color : colors.subList(0, Math.min(12, colors.size()))) {
            addColorShapes(bmp, color, frequencies.get(color), candidates);
        }
        for (int iteration = 0; iteration < MAXIMUM_SHAPES; iteration++) {
            Shape best = null;
            int bestGain = 256;
            for (Shape shape : candidates) {
                int gain = shapeGain(bmp, generated, shape);
                if (gain > bestGain) {
                    bestGain = gain;
                    best = shape;
                }
            }
            if (best == null) {
                break;
            }
            applyShape(generated, bmp, best);
            definition.shapes.add(best);
            candidates.remove(best);
        }
    }

    private static void addColorShapes(Bmp bmp, int color, int colorCount, List<Shape> output) {
        int x0 = bmp.width;
        int y0 = bmp.height;
        int x1 = -1;
        int y1 = -1;
        for (int y = 0; y < bmp.height; y++) {
            for (int x = 0; x < bmp.width; x++) {
                if (bmp.color(x, y) == color) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 - x0 < 4 || y1 - y0 < 2) {
            return;
        }
        for (int stroke = 1; stroke <= 8; stroke++) {
            Shape rectangle = new Shape(1, color, x0, y0, x1, y1, stroke);
            if (shapeCoverage(bmp, color, colorCount, rectangle)) {
                output.add(rectangle);
                break;
            }
        }
        Shape fill = new Shape(2, color, x0, y0, x1, y1, 0);
        if (shapeCoverage(bmp, color, colorCount, fill)) {
            output.add(fill);
        }
        for (int stroke = 1; stroke <= 6; stroke++) {
            Shape outline = new Shape(3, color, x0, y0, x1, y1, stroke);
            if (shapeCoverage(bmp, color, colorCount, outline)) {
                output.add(outline);
                break;
            }
        }
    }

    private static boolean shapeCoverage(Bmp bmp, int color, int colorCount, Shape shape) {
        int matched = 0;
        int area = 0;
        for (int y = shape.y0; y <= shape.y1; y++) {
            for (int x = shape.x0; x <= shape.x1; x++) {
                if (shape.contains(x, y)) {
                    area++;
                    if (bmp.color(x, y) == color) {
                        matched++;
                    }
                }
            }
        }
        return matched >= 64 && matched * 100 >= area * 55 && matched * 100 >= colorCount * 55;
    }

    private static int shapeGain(Bmp bmp, byte[] generated, Shape shape) {
        int gain = 0;
        for (int y = shape.y0; y <= shape.y1; y++) {
            for (int x = shape.x0; x <= shape.x1; x++) {
                if (!shape.contains(x, y)) {
                    continue;
                }
                int position = bmp.pixelOffset(x, y);
                for (int channel = 0; channel < 3; channel++) {
                    int actual = Byte.toUnsignedInt(bmp.input[position + channel]);
                    int predicted = Byte.toUnsignedInt(generated[position + channel]);
                    int replacement = shape.colorComponentForBgr(channel);
                    gain += Math.abs(actual - predicted) - Math.abs(actual - replacement);
                }
            }
        }
        return gain;
    }

    private static byte[] render(Definition definition) {
        Bmp bmp = definition.bmp;
        byte[] output = new byte[bmp.input.length];
        System.arraycopy(bmp.input, 0, output, 0, HEADER_BYTES);
        for (int y = 0; y < bmp.height; y++) {
            for (int x = 0; x < bmp.width; x++) {
                int position = bmp.pixelOffset(x, y);
                for (int channel = 0; channel < 3; channel++) {
                    Channel formula = definition.channels[channel];
                    int value = clamp((int) evaluate(formula.coefficients, formula.mode, formula.denominator,
                            bmp.width, bmp.height, x, y));
                    int bgrChannel = channel == 0 ? 2 : channel == 1 ? 1 : 0;
                    output[position + bgrChannel] = (byte) value;
                }
            }
        }
        for (Shape shape : definition.shapes) {
            applyShape(output, bmp, shape);
        }
        return output;
    }

    private static void applyShape(byte[] output, Bmp bmp, Shape shape) {
        for (int y = shape.y0; y <= shape.y1; y++) {
            for (int x = shape.x0; x <= shape.x1; x++) {
                if (shape.contains(x, y)) {
                    int position = bmp.pixelOffset(x, y);
                    for (int channel = 0; channel < 3; channel++) {
                        output[position + channel] = (byte) shape.colorComponentForBgr(channel);
                    }
                }
            }
        }
    }

    private static byte[] serialize(Definition definition) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            writeVarInt(output, definition.bmp.width);
            writeVarInt(output, definition.bmp.height);
            output.write(definition.bmp.input, 0, HEADER_BYTES);
            for (Channel channel : definition.channels) {
                output.writeByte(channel.mode);
                writeVarInt(output, channel.denominator);
                for (int coefficient : channel.coefficients) {
                    output.writeInt(coefficient);
                }
            }
            writeVarInt(output, definition.shapes.size());
            for (Shape shape : definition.shapes) {
                output.writeByte(shape.type);
                output.writeInt(shape.color);
                writeVarInt(output, shape.x0);
                writeVarInt(output, shape.y0);
                writeVarInt(output, shape.x1);
                writeVarInt(output, shape.y1);
                writeVarInt(output, shape.stroke);
            }
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory scene-discovery serialization failed", exception);
        }
    }

    private static Definition parse(byte[] serialized) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(serialized));
        int width = readVarInt(input);
        int height = readVarInt(input);
        byte[] header = input.readNBytes(HEADER_BYTES);
        if (header.length != HEADER_BYTES || width <= 0 || height <= 0) {
            throw new IOException("Invalid discovered scene header");
        }
        long rowStrideLong = ((width * 3L + 3) / 4) * 4;
        long expectedSize = HEADER_BYTES + rowStrideLong * height;
        if (rowStrideLong > Integer.MAX_VALUE || expectedSize > 2_000_000
                || expectedSize > Integer.MAX_VALUE) {
            throw new IOException("Discovered scene exceeds the decoder limit");
        }
        int rowStride = (int) rowStrideLong;
        byte[] raw = new byte[(int) expectedSize];
        System.arraycopy(header, 0, raw, 0, HEADER_BYTES);
        Bmp bmp = Bmp.parse(raw);
        if (bmp == null || bmp.width != width || bmp.height != height || bmp.input.length != raw.length) {
            throw new IOException("Unsupported discovered BMP layout");
        }
        // Parse validates dimensions from the serialized header, not the zero-filled pixel buffer length alone.
        bmp = new Bmp(raw, width, height, rowStride);
        Channel[] channels = new Channel[3];
        for (int channel = 0; channel < 3; channel++) {
            int mode = input.readUnsignedByte();
            int denominator = readVarInt(input);
            if (mode < 0 || mode > 4 || mode == 0 && denominator != 0 || mode != 0 && denominator <= 0) {
                throw new IOException("Invalid discovered background family");
            }
            int[] coefficients = new int[COEFFICIENTS];
            for (int index = 0; index < COEFFICIENTS; index++) {
                coefficients[index] = input.readInt();
            }
            channels[channel] = new Channel(mode, denominator, coefficients);
        }
        int shapeCount = readVarInt(input);
        if (shapeCount > MAXIMUM_SHAPES) {
            throw new IOException("Too many discovered shapes");
        }
        List<Shape> shapes = new ArrayList<>(shapeCount);
        for (int index = 0; index < shapeCount; index++) {
            int type = input.readUnsignedByte();
            int color = input.readInt();
            int x0 = readVarInt(input);
            int y0 = readVarInt(input);
            int x1 = readVarInt(input);
            int y1 = readVarInt(input);
            int stroke = readVarInt(input);
            if (type < 1 || type > 3 || x0 < 0 || y0 < 0 || x1 >= width || y1 >= height
                    || x1 < x0 || y1 < y0 || stroke > 16) {
                throw new IOException("Invalid discovered shape");
            }
            shapes.add(new Shape(type, color, x0, y0, x1, y1, stroke));
        }
        if (input.available() != 0) {
            throw new IOException("Trailing discovered scene bytes");
        }
        return new Definition(bmp, channels, shapes);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static void writeVarInt(DataOutputStream output, int value) throws IOException {
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            output.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte(remaining);
    }

    private static int readVarInt(DataInputStream input) throws IOException {
        int value = 0;
        for (int index = 0; index < 5; index++) {
            int next = input.readUnsignedByte();
            value |= (next & 0x7F) << (index * 7);
            if ((next & 0x80) == 0) {
                return value;
            }
        }
        throw new IOException("Oversized discovered scene varint");
    }

    private record Channel(int mode, int denominator, int[] coefficients) {
    }

    private record Definition(Bmp bmp, Channel[] channels, List<Shape> shapes) {
    }

    private record Shape(int type, int color, int x0, int y0, int x1, int y1, int stroke) {
        private boolean contains(int x, int y) {
            if (x < x0 || x > x1 || y < y0 || y > y1) {
                return false;
            }
            if (type == 1) {
                return x - x0 < stroke || x1 - x < stroke || y - y0 < stroke || y1 - y < stroke;
            }
            double radiusX = (x1 - x0) / 2.0;
            double radiusY = (y1 - y0) / 2.0;
            double dx = x - (x0 + x1) / 2.0;
            double dy = y - (y0 + y1) / 2.0;
            double outer = dx * dx / (radiusX * radiusX) + dy * dy / (radiusY * radiusY);
            if (outer > 1.0) {
                return false;
            }
            if (type == 2) {
                return true;
            }
            double innerX = radiusX - stroke;
            double innerY = radiusY - stroke;
            return innerX <= 0 || innerY <= 0
                    || dx * dx / (innerX * innerX) + dy * dy / (innerY * innerY) > 1.0;
        }

        private int colorComponentForBgr(int channel) {
            return switch (channel) {
                case 0 -> color & 0xFF;
                case 1 -> (color >>> 8) & 0xFF;
                default -> (color >>> 16) & 0xFF;
            };
        }
    }

    private static final class Bmp {
        private final byte[] input;
        private final int width;
        private final int height;
        private final int rowStride;

        private Bmp(byte[] input, int width, int height, int rowStride) {
            this.input = input;
            this.width = width;
            this.height = height;
            this.rowStride = rowStride;
        }

        private static Bmp parse(byte[] input) {
            if (input.length < HEADER_BYTES || input[0] != 'B' || input[1] != 'M') {
                return null;
            }
            int width = littleEndian(input, 18);
            int height = littleEndian(input, 22);
            if (width <= 0 || height <= 0 || littleEndian(input, 10) != HEADER_BYTES
                    || littleEndianShort(input, 28) != 24 || littleEndian(input, 30) != 0) {
                return null;
            }
            long rowStride = ((width * 3L + 3) / 4) * 4;
            long expected = HEADER_BYTES + rowStride * height;
            if (expected != input.length || littleEndian(input, 2) != input.length) {
                return null;
            }
            return new Bmp(input, width, height, (int) rowStride);
        }

        private int pixelOffset(int x, int y) {
            return HEADER_BYTES + (height - 1 - y) * rowStride + x * 3;
        }

        private int channel(int x, int y, int rgbChannel) {
            int bgrChannel = rgbChannel == 0 ? 2 : rgbChannel == 1 ? 1 : 0;
            return Byte.toUnsignedInt(input[pixelOffset(x, y) + bgrChannel]);
        }

        private int color(int x, int y) {
            return (channel(x, y, 0) << 16) | (channel(x, y, 1) << 8) | channel(x, y, 2);
        }

        private static int littleEndianShort(byte[] input, int offset) {
            return (input[offset] & 0xFF) | (input[offset + 1] & 0xFF) << 8;
        }

        private static int littleEndian(byte[] input, int offset) {
            return (input[offset] & 0xFF) | (input[offset + 1] & 0xFF) << 8
                    | (input[offset + 2] & 0xFF) << 16 | (input[offset + 3] & 0xFF) << 24;
        }
    }
}
