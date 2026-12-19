package io.sferapi.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Quadtree of independently fitted regional polynomial backgrounds with an exact residual. */
final class SceneRegionFormula {
    private static final int HEADER_BYTES = 54;
    private static final int SCALE = 256;
    private static final int FEATURES = 6;
    private static final int MAX_DEPTH = 3;
    private static final int MAX_NODES = 127;
    private static final int MAX_BYTES = 2_000_000;
    private static final int LEAF_PARAMETER_BYTES = 3 * FEATURES * 4;
    private static final int SPLIT_MARGIN_BYTES = 24;

    private SceneRegionFormula() {
    }

    record Candidate(byte[] serialized, int[] parameters, byte[] generated) {
    }

    record Restored(int[] parameters, byte[] generated) {
    }

    static Candidate fit(byte[] input, int offset, int length) {
        Bmp bmp = Bmp.parse(input);
        if (bmp == null || offset != 0 || length != input.length) {
            return null;
        }
        Node root = buildNode(bmp, 0, 0, bmp.width, bmp.height, 0);
        Definition definition = new Definition(bmp, root);
        byte[] serialized = serialize(definition);
        int[] summary = {bmp.width, bmp.height, root.leafCount(), root.treeDepth()};
        return new Candidate(serialized, summary, render(definition));
    }

    static Restored restore(byte[] serialized, int expectedSize) throws IOException {
        Definition definition = parse(serialized);
        byte[] generated = render(definition);
        if (generated.length != expectedSize) {
            throw new IOException("Regional scene dimensions do not match the block");
        }
        return new Restored(new int[] {definition.bmp.width, definition.bmp.height,
                definition.root.leafCount(), definition.root.treeDepth()}, generated);
    }

    static String describe(int[] parameters) {
        return "size=" + parameters[0] + "x" + parameters[1]
                + "; regions=" + parameters[2] + "; depth=" + parameters[3];
    }

    private static Node buildNode(Bmp bmp, int x0, int y0, int x1, int y1, int depth) {
        Channel[] channels = new Channel[3];
        for (int channel = 0; channel < 3; channel++) {
            channels[channel] = fitChannel(bmp, channel, x0, y0, x1, y1);
        }
        Node leaf = new Node(x0, y0, x1, y1, channels, null);
        leaf.cost = residualCost(bmp, leaf) + LEAF_PARAMETER_BYTES;
        int width = x1 - x0;
        int height = y1 - y0;
        if (depth >= MAX_DEPTH || width < 48 || height < 48) {
            return leaf;
        }
        int middleX = x0 + width / 2;
        int middleY = y0 + height / 2;
        Node[] children = {
                buildNode(bmp, x0, y0, middleX, middleY, depth + 1),
                buildNode(bmp, middleX, y0, x1, middleY, depth + 1),
                buildNode(bmp, x0, middleY, middleX, y1, depth + 1),
                buildNode(bmp, middleX, middleY, x1, y1, depth + 1)
        };
        double splitCost = 1.0;
        for (Node child : children) {
            splitCost += child.cost;
        }
        if (splitCost + SPLIT_MARGIN_BYTES < leaf.cost) {
            Node split = new Node(x0, y0, x1, y1, channels, children);
            split.cost = splitCost;
            return split;
        }
        return leaf;
    }

    private static Channel fitChannel(Bmp bmp, int channel, int x0, int y0, int x1, int y1) {
        int stepX = Math.max(1, (x1 - x0) / 64);
        int stepY = Math.max(1, (y1 - y0) / 64);
        List<Integer> xs = new ArrayList<>();
        List<Integer> ys = new ArrayList<>();
        List<Double> targets = new ArrayList<>();
        for (int y = y0; y < y1; y += stepY) {
            for (int x = x0; x < x1; x += stepX) {
                xs.add(x);
                ys.add(y);
                targets.add((double) bmp.channel(x, y, channel));
            }
        }
        boolean[] keep = new boolean[targets.size()];
        Arrays.fill(keep, true);
        double[] solution = null;
        for (int iteration = 0; iteration < 2; iteration++) {
            double[][] normal = new double[FEATURES][FEATURES + 1];
            for (int sample = 0; sample < targets.size(); sample++) {
                if (!keep[sample]) {
                    continue;
                }
                double[] row = features(xs.get(sample) - x0, ys.get(sample) - y0, x1 - x0, y1 - y0);
                for (int left = 0; left < FEATURES; left++) {
                    for (int right = 0; right < FEATURES; right++) {
                        normal[left][right] += row[left] * row[right];
                    }
                    normal[left][FEATURES] += row[left] * targets.get(sample);
                }
            }
            solution = solve(normal);
            if (solution == null) {
                return new Channel(new int[FEATURES]);
            }
            if (iteration == 0) {
                double[] errors = new double[targets.size()];
                for (int sample = 0; sample < targets.size(); sample++) {
                    errors[sample] = Math.abs(evaluate(solution, xs.get(sample) - x0, ys.get(sample) - y0,
                            x1 - x0, y1 - y0) - targets.get(sample));
                }
                double[] sorted = errors.clone();
                Arrays.sort(sorted);
                double threshold = Math.max(1.0, sorted[(int) (sorted.length * 0.85)]);
                for (int sample = 0; sample < keep.length; sample++) {
                    keep[sample] = errors[sample] <= threshold;
                }
            }
        }
        int[] quantized = new int[FEATURES];
        for (int index = 0; index < FEATURES; index++) {
            quantized[index] = (int) Math.max(-16_777_216, Math.min(16_777_215,
                    Math.round(solution[index] * SCALE)));
        }
        return new Channel(quantized);
    }

    private static double residualCost(Bmp bmp, Node node) {
        int[] histogram = new int[256];
        for (int y = node.y0; y < node.y1; y++) {
            for (int x = node.x0; x < node.x1; x++) {
                for (int channel = 0; channel < 3; channel++) {
                    int prediction = clamp((int) evaluate(node.channels[channel].coefficients,
                            x - node.x0, y - node.y0, node.x1 - node.x0, node.y1 - node.y0));
                    int residual = (bmp.channel(x, y, channel) - prediction) & 0xFF;
                    histogram[residual]++;
                }
            }
        }
        double bits = 0.0;
        int total = (node.x1 - node.x0) * (node.y1 - node.y0) * 3;
        for (int count : histogram) {
            if (count != 0) {
                double probability = (double) count / total;
                bits -= count * Math.log(probability) / Math.log(2);
                }
        }
        return bits / 8.0;
    }

    private static double[] features(int x, int y, int width, int height) {
        double u = x / (double) width;
        double v = y / (double) height;
        return new double[] {1.0, u, v, u * u, u * v, v * v};
    }

    private static double evaluate(double[] coefficients, int x, int y, int width, int height) {
        double[] features = features(x, y, width, height);
        double value = 0.0;
        for (int index = 0; index < FEATURES; index++) {
            value += features[index] * coefficients[index];
        }
        return value;
    }

    private static double evaluate(int[] coefficients, int x, int y, int width, int height) {
        double[] features = features(x, y, width, height);
        double value = 0.0;
        for (int index = 0; index < FEATURES; index++) {
            value += features[index] * coefficients[index] / SCALE;
        }
        return value;
    }

    private static double[] solve(double[][] augmented) {
        for (int column = 0; column < FEATURES; column++) {
            int pivot = column;
            for (int row = column + 1; row < FEATURES; row++) {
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
            for (int entry = column; entry <= FEATURES; entry++) {
                augmented[column][entry] /= divisor;
            }
            for (int row = 0; row < FEATURES; row++) {
                if (row == column) {
                    continue;
                }
                double factor = augmented[row][column];
                for (int entry = column; entry <= FEATURES; entry++) {
                    augmented[row][entry] -= factor * augmented[column][entry];
                }
            }
        }
        double[] result = new double[FEATURES];
        for (int index = 0; index < FEATURES; index++) {
            result[index] = augmented[index][FEATURES];
            if (!Double.isFinite(result[index]) || Math.abs(result[index]) > 1.0e7) {
                return null;
            }
        }
        return result;
    }

    private static byte[] render(Definition definition) {
        Bmp bmp = definition.bmp;
        byte[] output = new byte[bmp.input.length];
        System.arraycopy(bmp.input, 0, output, 0, HEADER_BYTES);
        renderNode(output, bmp, definition.root);
        return output;
    }

    private static void renderNode(byte[] output, Bmp bmp, Node node) {
        if (node.children != null) {
            for (Node child : node.children) {
                renderNode(output, bmp, child);
            }
            return;
        }
        for (int y = node.y0; y < node.y1; y++) {
            for (int x = node.x0; x < node.x1; x++) {
                int position = bmp.pixelOffset(x, y);
                for (int channel = 0; channel < 3; channel++) {
                    int value = clamp((int) evaluate(node.channels[channel].coefficients,
                            x - node.x0, y - node.y0, node.x1 - node.x0, node.y1 - node.y0));
                    int bgr = channel == 0 ? 2 : channel == 1 ? 1 : 0;
                    output[position + bgr] = (byte) value;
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
            writeNode(output, definition.root);
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("In-memory regional scene serialization failed", exception);
        }
    }

    private static void writeNode(DataOutputStream output, Node node) throws IOException {
        if (node.children == null) {
            output.writeByte(0);
            for (Channel channel : node.channels) {
                for (int coefficient : channel.coefficients) {
                    output.writeInt(coefficient);
                }
            }
            return;
        }
        output.writeByte(1);
        for (Node child : node.children) {
            writeNode(output, child);
        }
    }

    private static Definition parse(byte[] serialized) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(serialized));
        int width = readVarInt(input);
        int height = readVarInt(input);
        byte[] header = input.readNBytes(HEADER_BYTES);
        long rowStrideLong = ((width * 3L + 3) / 4) * 4;
        long expected = HEADER_BYTES + rowStrideLong * height;
        if (header.length != HEADER_BYTES || width <= 0 || height <= 0
                || expected > MAX_BYTES || expected > Integer.MAX_VALUE) {
            throw new IOException("Invalid regional scene dimensions");
        }
        byte[] raw = new byte[(int) expected];
        System.arraycopy(header, 0, raw, 0, HEADER_BYTES);
        Bmp bmp = new Bmp(raw, width, height, (int) rowStrideLong);
        NodeCounter counter = new NodeCounter();
        Node root = readNode(input, 0, 0, width, height, 0, counter);
        if (input.available() != 0) {
            throw new IOException("Trailing regional scene bytes");
        }
        return new Definition(bmp, root);
    }

    private static Node readNode(DataInputStream input, int x0, int y0, int x1, int y1,
                                 int depth, NodeCounter counter) throws IOException {
        if (++counter.count > MAX_NODES || depth > MAX_DEPTH) {
            throw new IOException("Regional scene tree is too large");
        }
        int type = input.readUnsignedByte();
        if (type == 0) {
            Channel[] channels = new Channel[3];
            for (int channel = 0; channel < 3; channel++) {
                int[] coefficients = new int[FEATURES];
                for (int index = 0; index < FEATURES; index++) {
                    coefficients[index] = input.readInt();
                }
                channels[channel] = new Channel(coefficients);
            }
            return new Node(x0, y0, x1, y1, channels, null);
        }
        if (type != 1 || depth == MAX_DEPTH || x1 - x0 < 2 || y1 - y0 < 2) {
            throw new IOException("Invalid regional scene split");
        }
        int middleX = x0 + (x1 - x0) / 2;
        int middleY = y0 + (y1 - y0) / 2;
        Node[] children = {
                readNode(input, x0, y0, middleX, middleY, depth + 1, counter),
                readNode(input, middleX, y0, x1, middleY, depth + 1, counter),
                readNode(input, x0, middleY, middleX, y1, depth + 1, counter),
                readNode(input, middleX, middleY, x1, y1, depth + 1, counter)
        };
        return new Node(x0, y0, x1, y1, null, children);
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
        throw new IOException("Oversized regional scene varint");
    }

    private record Channel(int[] coefficients) {
    }

    private record Definition(Bmp bmp, Node root) {
    }

    private static final class NodeCounter {
        private int count;
    }

    private static final class Node {
        private final int x0;
        private final int y0;
        private final int x1;
        private final int y1;
        private final Channel[] channels;
        private final Node[] children;
        private double cost;

        private Node(int x0, int y0, int x1, int y1, Channel[] channels, Node[] children) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.channels = channels;
            this.children = children;
        }

        private int leafCount() {
            if (children == null) {
                return 1;
            }
            int count = 0;
            for (Node child : children) {
                count += child.leafCount();
            }
            return count;
        }

        private int treeDepth() {
            if (children == null) {
                return 0;
            }
            int depth = 0;
            for (Node child : children) {
                depth = Math.max(depth, child.treeDepth());
            }
            return depth + 1;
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
            if (input.length < HEADER_BYTES || input.length > MAX_BYTES || input[0] != 'B' || input[1] != 'M') {
                return null;
            }
            int width = littleEndian(input, 18);
            int height = littleEndian(input, 22);
            long rowStride = ((width * 3L + 3) / 4) * 4;
            long expected = HEADER_BYTES + rowStride * height;
            if (width <= 0 || height <= 0 || expected != input.length
                    || littleEndian(input, 2) != input.length || littleEndian(input, 10) != HEADER_BYTES
                    || littleEndianShort(input, 28) != 24 || littleEndian(input, 30) != 0) {
                return null;
            }
            return new Bmp(input, width, height, (int) rowStride);
        }

        private int pixelOffset(int x, int y) {
            return HEADER_BYTES + (height - 1 - y) * rowStride + x * 3;
        }

        private int channel(int x, int y, int rgbChannel) {
            int bgr = rgbChannel == 0 ? 2 : rgbChannel == 1 ? 1 : 0;
            return Byte.toUnsignedInt(input[pixelOffset(x, y) + bgr]);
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
