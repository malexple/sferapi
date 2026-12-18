package io.sferapi.cli;

import io.sferapi.core.FormulaAnalysis;
import io.sferapi.core.SphereRouteTransform;
import io.sferapi.core.SphereRouteTransform.Vertex;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Formula-route, transition-matrix and residual atlas for one input file. */
final class FormulaPngRenderer {
    private static final int WIDTH = 1600;
    private static final int HEIGHT = 1100;
    private static final double CENTER_X = 405;
    private static final double CENTER_Y = 625;
    private static final double RADIUS = 350;
    private static final int MAXIMUM_EDGES = 5000;

    private FormulaPngRenderer() {
    }

    static void write(Path output, byte[] input, FormulaAnalysis analysis, String sourceName) throws IOException {
        int[] frequencies = new int[256];
        for (byte value : input) {
            frequencies[Byte.toUnsignedInt(value)]++;
        }
        Projected[] projected = project(SphereRouteTransform.vertices(analysis.mapId()));
        byte[] outcomes = outcomes(analysis);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            configure(graphics);
            background(graphics);
            summary(graphics, analysis, sourceName);
            sphere(graphics);
            route(graphics, input, outcomes, projected);
            vertices(graphics, projected, frequencies);
            sidePanel(graphics, analysis);
            transitionMatrix(graphics, input);
            residualHistogram(graphics, analysis);
            legend(graphics);
        } finally {
            graphics.dispose();
        }
        Path absolute = output.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        if (!ImageIO.write(image, "png", output.toFile())) {
            throw new IOException("PNG writer is not available");
        }
    }

    private static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    private static void background(Graphics2D graphics) {
        graphics.setPaint(new GradientPaint(0, 0, new Color(6, 12, 25), WIDTH, HEIGHT, new Color(20, 29, 48)));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setColor(new Color(235, 243, 255));
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
        graphics.drawString("SferaPi / formula atlas", 42, 52);
    }

    private static void summary(Graphics2D graphics, FormulaAnalysis analysis, String sourceName) {
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        graphics.setColor(new Color(143, 167, 198));
        graphics.drawString(abbreviate(sourceName, 70), 44, 82);
        String summary = String.format("map=%d  input=%d  archive=%d  blocks=%d  parameters=%d  residual=%d",
                analysis.mapId(), analysis.inputSize(), analysis.archiveBytes(), analysis.blocks().size(),
                analysis.parameterBytes(), analysis.residualBytes());
        graphics.setColor(new Color(205, 222, 243));
        graphics.drawString(summary, 44, 112);
    }

    private static void sphere(Graphics2D graphics) {
        graphics.setStroke(new BasicStroke(1.3f));
        graphics.setColor(new Color(77, 120, 168, 120));
        graphics.draw(new Ellipse2D.Double(CENTER_X - RADIUS, CENTER_Y - RADIUS, RADIUS * 2, RADIUS * 2));
        graphics.setColor(new Color(77, 120, 168, 55));
        graphics.draw(new Ellipse2D.Double(CENTER_X - RADIUS, CENTER_Y - 100, RADIUS * 2, 200));
        graphics.draw(new Ellipse2D.Double(CENTER_X - 130, CENTER_Y - RADIUS, 260, RADIUS * 2));
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        graphics.setColor(new Color(158, 182, 211));
        graphics.drawString("Actual route: green = exact prediction, red = correction", 75, 225);
    }

    private static void route(Graphics2D graphics, byte[] input, byte[] outcomes, Projected[] projected) {
        if (input.length < 2) {
            return;
        }
        int stride = Math.max(1, (input.length - 1) / MAXIMUM_EDGES);
        graphics.setStroke(new BasicStroke(1.15f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int index = 1; index < input.length; index += stride) {
            Projected from = projected[Byte.toUnsignedInt(input[index - 1])];
            Projected to = projected[Byte.toUnsignedInt(input[index])];
            int outcome = index < outcomes.length ? outcomes[index] : 0;
            int red = outcome == 2 ? 245 : outcome == 1 ? 48 : 54;
            int green = outcome == 2 ? 83 : outcome == 1 ? 211 : 176;
            int blue = outcome == 2 ? 105 : outcome == 1 ? 128 : 224;
            double depth = (from.depth() + to.depth()) / 2.0;
            int alpha = (int) Math.round(32 + 90 * (depth + 1.0) / 2.0);
            graphics.setColor(new Color(red, green, blue, alpha));
            graphics.drawLine((int) from.x(), (int) from.y(), (int) to.x(), (int) to.y());
        }
        graphics.setStroke(new BasicStroke(1.0f));
    }

    private static void vertices(Graphics2D graphics, Projected[] projected, int[] frequencies) {
        int maximum = 1;
        for (int frequency : frequencies) {
            maximum = Math.max(maximum, frequency);
        }
        List<Projected> sorted = new ArrayList<>(List.of(projected));
        sorted.sort(Comparator.comparingDouble(Projected::depth));
        for (Projected point : sorted) {
            int frequency = frequencies[point.symbol()];
            double intensity = frequency == 0 ? 0.0 : Math.log1p(frequency) / Math.log1p(maximum);
            boolean front = point.depth() > 0;
            double size = frequency > 0 ? 4 + 7 * intensity : front ? 3.5 : 2.0;
            int alpha = front ? 235 : 75;
            graphics.setColor(frequency > 0
                    ? new Color((int) (45 + 200 * intensity), (int) (220 - 90 * intensity),
                    (int) (240 - 130 * intensity), alpha)
                    : new Color(112, 137, 165, alpha));
            graphics.fill(new Ellipse2D.Double(point.x() - size / 2, point.y() - size / 2, size, size));
        }
    }

    private static void sidePanel(Graphics2D graphics, FormulaAnalysis analysis) {
        graphics.setColor(new Color(13, 25, 44, 235));
        graphics.fillRoundRect(825, 135, 730, 160, 20, 20);
        graphics.setColor(new Color(54, 79, 111));
        graphics.drawRoundRect(825, 135, 730, 160, 20, 20);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        graphics.setColor(new Color(230, 240, 253));
        graphics.drawString("Selected blocks", 850, 168);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        int y = 195;
        for (FormulaAnalysis.BlockAnalysis block : analysis.blocks().stream().limit(5).toList()) {
            graphics.setColor(new Color(110, 139, 174));
            graphics.drawString(String.format("#%d @%d", block.index(), block.offset()), 850, y);
            graphics.setColor(new Color(209, 226, 246));
            graphics.drawString(String.format("%s / %s  %d B  hit %.1f%%", block.family(), block.residual(),
                    block.totalBytes(), block.exactPredictionPercent()), 970, y);
            y += 21;
        }
        if (analysis.blocks().size() > 5) {
            graphics.setColor(new Color(110, 139, 174));
            graphics.drawString("… " + (analysis.blocks().size() - 5) + " more blocks in the report", 850, y);
        }
    }

    private static void transitionMatrix(Graphics2D graphics, byte[] input) {
        int[][] transitions = new int[256][256];
        int maximum = 1;
        for (int index = 1; index < input.length; index++) {
            int from = Byte.toUnsignedInt(input[index - 1]);
            int to = Byte.toUnsignedInt(input[index]);
            transitions[from][to]++;
            maximum = Math.max(maximum, transitions[from][to]);
        }
        int x = 850;
        int y = 355;
        int size = 512;
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        graphics.setColor(new Color(230, 240, 253));
        graphics.drawString("Byte transition matrix (log count)", x, 330);
        double denominator = Math.log1p(maximum);
        for (int from = 0; from < 256; from++) {
            for (int to = 0; to < 256; to++) {
                int count = transitions[from][to];
                if (count == 0) {
                    continue;
                }
                double intensity = Math.log1p(count) / denominator;
                graphics.setColor(new Color((int) (25 + 225 * intensity),
                        (int) (45 + 165 * intensity), (int) (85 + 120 * intensity), 235));
                graphics.fillRect(x + to * 2, y + from * 2, 2, 2);
            }
        }
        graphics.setColor(new Color(64, 88, 117));
        graphics.drawRect(x - 1, y - 1, size + 1, size + 1);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        graphics.setColor(new Color(126, 151, 181));
        graphics.drawString("previous byte → vertical; next byte → horizontal", x, y + size + 22);
    }

    private static void residualHistogram(Graphics2D graphics, FormulaAnalysis analysis) {
        int[] histogram = new int[256];
        boolean ranks = false;
        for (FormulaAnalysis.BlockAnalysis block : analysis.blocks()) {
            int[] source = block.meanRank() >= 0.0 ? block.rankHistogram() : block.residualHistogram();
            ranks |= block.meanRank() >= 0.0;
            for (int index = 0; index < 256; index++) {
                histogram[index] += source[index];
            }
        }
        int maximum = 1;
        for (int count : histogram) {
            maximum = Math.max(maximum, count);
        }
        int x = 850;
        int y = 990;
        int height = 65;
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        graphics.setColor(new Color(230, 240, 253));
        graphics.drawString(ranks ? "MTF rank histogram" : "Residual byte histogram", x, 955);
        double denominator = Math.log1p(maximum);
        for (int value = 0; value < 256; value++) {
            if (histogram[value] == 0) {
                continue;
            }
            int bar = Math.max(1, (int) Math.round(height * Math.log1p(histogram[value]) / denominator));
            graphics.setColor(value == 0 ? new Color(61, 215, 151) : new Color(87, 169, 231));
            graphics.fillRect(x + value * 2, y + height - bar, 2, bar);
        }
        graphics.setColor(new Color(64, 88, 117));
        graphics.drawLine(x, y + height, x + 512, y + height);
    }

    private static void legend(Graphics2D graphics) {
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        graphics.setColor(new Color(126, 151, 181));
        graphics.drawString("Vertex size/color = log byte frequency; route is uniformly sampled for readability.",
                52, 1035);
    }

    private static byte[] outcomes(FormulaAnalysis analysis) {
        byte[] result = new byte[analysis.inputSize()];
        for (FormulaAnalysis.BlockAnalysis block : analysis.blocks()) {
            System.arraycopy(block.predictionOutcomes(), 0, result, block.offset(), block.length());
        }
        return result;
    }

    private static Projected[] project(List<Vertex> vertices) {
        double yaw = Math.toRadians(-31);
        double pitch = Math.toRadians(19);
        double cosYaw = Math.cos(yaw);
        double sinYaw = Math.sin(yaw);
        double cosPitch = Math.cos(pitch);
        double sinPitch = Math.sin(pitch);
        Projected[] projected = new Projected[vertices.size()];
        for (Vertex vertex : vertices) {
            double rotatedX = cosYaw * vertex.x() + sinYaw * vertex.z();
            double rotatedZ = -sinYaw * vertex.x() + cosYaw * vertex.z();
            double rotatedY = cosPitch * vertex.y() - sinPitch * rotatedZ;
            double depth = sinPitch * vertex.y() + cosPitch * rotatedZ;
            double perspective = 0.94 + 0.06 * depth;
            projected[vertex.symbol()] = new Projected(vertex.symbol(),
                    CENTER_X + rotatedX * RADIUS * perspective,
                    CENTER_Y - rotatedY * RADIUS * perspective,
                    depth);
        }
        return projected;
    }

    private static String abbreviate(String value, int maximum) {
        return value.length() <= maximum ? value : "…" + value.substring(value.length() - maximum + 1);
    }

    private record Projected(int symbol, double x, double y, double depth) {
    }
}
