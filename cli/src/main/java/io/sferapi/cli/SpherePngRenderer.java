package io.sferapi.cli;

import io.sferapi.core.ArchiveInfo;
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
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Dependency-free PNG rendering of the actual byte-to-sphere mapping. */
final class SpherePngRenderer {
    private static final int WIDTH = 1600;
    private static final int HEIGHT = 1000;
    private static final double CENTER_X = 455;
    private static final double CENTER_Y = 520;
    private static final double RADIUS = 390;

    private record Projected(int symbol, double x, double y, double depth) {
    }

    private SpherePngRenderer() {
    }

    static void write(
            Path output,
            byte[] data,
            int mapId,
            int maxSteps,
            String sourceName,
            ArchiveInfo archiveInfo
    ) throws IOException {
        if (maxSteps < 1) {
            throw new IllegalArgumentException("Visualization steps must be positive");
        }

        int[] frequencies = frequencies(data);
        Projected[] bySymbol = project(SphereRouteTransform.vertices(mapId));
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            configure(graphics);
            paintBackground(graphics);
            paintSphere(graphics);
            paintRoute(graphics, data, bySymbol, maxSteps);
            paintVertices(graphics, bySymbol, frequencies);
            paintLabels(graphics, bySymbol, frequencies);
            paintSidePanel(graphics, data, mapId, maxSteps, sourceName, archiveInfo, frequencies);
            paintLegend(graphics);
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

    private static void paintBackground(Graphics2D graphics) {
        graphics.setPaint(new GradientPaint(0, 0, new Color(7, 14, 29), WIDTH, HEIGHT, new Color(17, 28, 49)));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setColor(new Color(235, 243, 255));
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        graphics.drawString("SferaPi / SPAR", 42, 58);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        graphics.setColor(new Color(146, 167, 198));
        graphics.drawString("Spherical byte map · π-seeded geometry · adaptive route", 44, 88);
    }

    private static void paintSphere(Graphics2D graphics) {
        graphics.setStroke(new BasicStroke(1.4f));
        graphics.setColor(new Color(83, 129, 177, 120));
        graphics.draw(new Ellipse2D.Double(CENTER_X - RADIUS, CENTER_Y - RADIUS, RADIUS * 2, RADIUS * 2));
        graphics.setColor(new Color(83, 129, 177, 65));
        graphics.draw(new Ellipse2D.Double(CENTER_X - RADIUS, CENTER_Y - 105, RADIUS * 2, 210));
        graphics.draw(new Ellipse2D.Double(CENTER_X - 145, CENTER_Y - RADIUS, 290, RADIUS * 2));
        graphics.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1.0f,
                new float[]{4, 9}, 0));
        graphics.drawLine((int) (CENTER_X - RADIUS), (int) CENTER_Y, (int) (CENTER_X + RADIUS), (int) CENTER_Y);
        graphics.setStroke(new BasicStroke(1.0f));
    }

    private static Projected[] project(List<Vertex> vertices) {
        double yaw = Math.toRadians(-28);
        double pitch = Math.toRadians(18);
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
            double x = CENTER_X + rotatedX * RADIUS * perspective;
            double y = CENTER_Y - rotatedY * RADIUS * perspective;
            projected[vertex.symbol()] = new Projected(vertex.symbol(), x, y, depth);
        }
        return projected;
    }

    private static void paintRoute(Graphics2D graphics, byte[] data, Projected[] bySymbol, int maxSteps) {
        int routePoints = Math.min(data.length, maxSteps + 1);
        graphics.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int index = 1; index < routePoints; index++) {
            Projected from = bySymbol[Byte.toUnsignedInt(data[index - 1])];
            Projected to = bySymbol[Byte.toUnsignedInt(data[index])];
            double averageDepth = (from.depth() + to.depth()) / 2.0;
            int alpha = (int) Math.round(45 + 135 * (averageDepth + 1.0) / 2.0);
            float progress = (float) index / Math.max(1, routePoints - 1);
            int red = (int) Math.round(45 + 100 * progress);
            int green = (int) Math.round(220 - 70 * progress);
            graphics.setColor(new Color(red, green, 255, alpha));
            graphics.drawLine((int) from.x(), (int) from.y(), (int) to.x(), (int) to.y());
        }
        graphics.setStroke(new BasicStroke(1.0f));
    }

    private static void paintVertices(Graphics2D graphics, Projected[] bySymbol, int[] frequencies) {
        List<Projected> sorted = new ArrayList<>(List.of(bySymbol));
        sorted.sort(Comparator.comparingDouble(Projected::depth));
        for (Projected point : sorted) {
            boolean used = frequencies[point.symbol()] > 0;
            boolean front = point.depth() > 0;
            double size = used ? (front ? 9 : 6) : (front ? 4.5 : 3.0);
            Color color = used
                    ? new Color(70, 224, 238, front ? 240 : 90)
                    : new Color(126, 151, 181, front ? 130 : 45);
            graphics.setColor(color);
            graphics.fill(new Ellipse2D.Double(point.x() - size / 2, point.y() - size / 2, size, size));
        }
    }

    private static void paintLabels(Graphics2D graphics, Projected[] bySymbol, int[] frequencies) {
        List<Integer> symbols = mostFrequent(frequencies, 28);
        graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
        for (int symbol : symbols) {
            Projected point = bySymbol[symbol];
            if (point.depth() < -0.25) {
                continue;
            }
            String label = symbolLabel(symbol);
            graphics.setColor(new Color(3, 8, 18, 220));
            graphics.drawString(label, (int) point.x() + 7, (int) point.y() - 5);
            graphics.setColor(new Color(240, 248, 255, 235));
            graphics.drawString(label, (int) point.x() + 6, (int) point.y() - 6);
        }
    }

    private static void paintSidePanel(
            Graphics2D graphics,
            byte[] data,
            int mapId,
            int maxSteps,
            String sourceName,
            ArchiveInfo archiveInfo,
            int[] frequencies
    ) {
        int usedSymbols = 0;
        for (int frequency : frequencies) {
            if (frequency > 0) {
                usedSymbols++;
            }
        }
        int routePoints = Math.min(data.length, maxSteps + 1);

        graphics.setColor(new Color(15, 28, 48, 235));
        graphics.fillRoundRect(900, 125, 655, 790, 24, 24);
        graphics.setColor(new Color(56, 78, 108));
        graphics.drawRoundRect(900, 125, 655, 790, 24, 24);

        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        graphics.setColor(new Color(232, 241, 253));
        graphics.drawString("Map and route", 935, 175);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        graphics.setColor(new Color(155, 178, 208));

        int y = 215;
        y = detail(graphics, "source", abbreviate(sourceName, 54), y);
        y = detail(graphics, "map id", Integer.toString(mapId), y);
        y = detail(graphics, "input", data.length + " bytes", y);
        y = detail(graphics, "used symbols", usedSymbols + " / 256", y);
        y = detail(graphics, "route", routePoints + " vertices / " + Math.max(0, routePoints - 1) + " edges", y);
        if (archiveInfo != null) {
            y = detail(graphics, "archive", archiveInfo.codec().cliName() + ", " + archiveInfo.storedSize() + " payload bytes", y);
        }

        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        graphics.setColor(new Color(232, 241, 253));
        graphics.drawString("Most frequent byte symbols", 935, 425);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        List<Integer> top = mostFrequent(frequencies, 10);
        int maximum = top.isEmpty() ? 1 : frequencies[top.getFirst()];
        y = 460;
        for (int symbol : top) {
            graphics.setColor(new Color(185, 204, 228));
            graphics.drawString(symbolLabel(symbol), 938, y + 13);
            int width = Math.max(2, (int) Math.round(390.0 * frequencies[symbol] / maximum));
            graphics.setColor(new Color(42, 75, 106));
            graphics.fillRoundRect(995, y, 400, 16, 8, 8);
            graphics.setColor(new Color(54, 204, 221));
            graphics.fillRoundRect(995, y, width, 16, 8, 8);
            graphics.setColor(new Color(185, 204, 228));
            graphics.drawString(Integer.toString(frequencies[symbol]), 1410, y + 13);
            y += 28;
        }

        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        graphics.setColor(new Color(232, 241, 253));
        graphics.drawString("Input preview", 935, 770);
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        graphics.setColor(new Color(155, 178, 208));
        String preview = preview(data);
        int offset = 0;
        y = 803;
        while (offset < preview.length() && y < 890) {
            int end = Math.min(preview.length(), offset + 48);
            graphics.drawString(preview.substring(offset, end), 935, y);
            offset = end;
            y += 25;
        }
    }

    private static int detail(Graphics2D graphics, String name, String value, int y) {
        graphics.setColor(new Color(119, 145, 179));
        graphics.drawString(name, 935, y);
        graphics.setColor(new Color(219, 232, 248));
        graphics.drawString(value, 1090, y);
        return y + 31;
    }

    private static void paintLegend(Graphics2D graphics) {
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        graphics.setColor(new Color(143, 166, 197));
        graphics.drawString("Cyan nodes occur in the input; small grey nodes are unused.", 48, 940);
        graphics.drawString("The coloured polyline follows the first input bytes. Labels are ASCII characters or hex bytes.",
                48, 966);
    }

    private static int[] frequencies(byte[] data) {
        int[] frequencies = new int[256];
        for (byte value : data) {
            frequencies[Byte.toUnsignedInt(value)]++;
        }
        return frequencies;
    }

    private static List<Integer> mostFrequent(int[] frequencies, int limit) {
        List<Integer> symbols = new ArrayList<>();
        for (int symbol = 0; symbol < frequencies.length; symbol++) {
            if (frequencies[symbol] > 0) {
                symbols.add(symbol);
            }
        }
        symbols.sort(Comparator.<Integer>comparingInt(symbol -> frequencies[symbol]).reversed()
                .thenComparingInt(Integer::intValue));
        return symbols.subList(0, Math.min(limit, symbols.size()));
    }

    private static String symbolLabel(int symbol) {
        if (symbol == ' ') {
            return "SP";
        }
        if (symbol >= 33 && symbol <= 126) {
            return Character.toString((char) symbol);
        }
        return String.format("%02X", symbol);
    }

    private static String preview(byte[] data) {
        if (data.length == 0) {
            return "<empty>";
        }
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(data))
                    .toString();
            StringBuilder clean = new StringBuilder();
            for (int index = 0; index < text.length() && clean.length() < 144; index++) {
                char character = text.charAt(index);
                clean.append(Character.isISOControl(character) ? ' ' : character);
            }
            return clean.toString().trim();
        } catch (CharacterCodingException exception) {
            StringBuilder hex = new StringBuilder();
            for (int index = 0; index < Math.min(data.length, 48); index++) {
                if (index > 0) {
                    hex.append(' ');
                }
                hex.append(String.format("%02X", Byte.toUnsignedInt(data[index])));
            }
            return hex.toString();
        }
    }

    private static String abbreviate(String value, int maximum) {
        if (value.length() <= maximum) {
            return value;
        }
        return value.substring(0, maximum - 1) + "…";
    }
}
