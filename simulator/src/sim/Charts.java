package sim;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import javax.imageio.ImageIO;

/** Draws the load test results as PNG line charts using only the JDK. */
final class Charts {
    private static final int WIDTH = 900;
    private static final int HEIGHT = 520;
    private static final int LEFT = 70;
    private static final int RIGHT = 30;
    private static final int TOP = 90;
    private static final int BOTTOM = 70;
    private static final Color[] COLORS = {
        new Color(0x1f6feb), new Color(0xd9730d), new Color(0x2a9d55)
    };

    private Charts() {}

    static void write(Path folder, Map<LoadTest.Scenario, List<LoadTest.Result>> all)
            throws IOException {
        Map<String, ToDoubleFunction<LoadTest.Result>> lines = new LinkedHashMap<>();
        lines.put("Broadcast: within hop limit", r -> r.broadcastReachable);
        lines.put("Broadcast: all phones", r -> r.broadcastAll);
        lines.put("Private message delivered", r -> r.privateDelivered);
        draw(folder.resolve("network-size.png"), "Delivery as the network grows", "Phones",
                all, "Network size", s -> Integer.toString(s.phones), lines);
        draw(folder.resolve("packet-loss.png"), "Delivery with packet loss (200 phones)",
                "Packet loss", all, "Packet loss", s -> Math.round(s.loss * 100) + "%", lines);
        draw(folder.resolve("hop-limit.png"), "Delivery by hop limit", "Hop limit",
                all, "Hop limit", s -> Integer.toString(s.hopLimit), lines);
    }

    private static void draw(
            Path file,
            String title,
            String xLabel,
            Map<LoadTest.Scenario, List<LoadTest.Result>> all,
            String group,
            Function<LoadTest.Scenario, String> tick,
            Map<String, ToDoubleFunction<LoadTest.Result>> lines)
            throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        g.drawString(title, LEFT, 32);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        int plotWidth = WIDTH - LEFT - RIGHT;
        int plotHeight = HEIGHT - TOP - BOTTOM;
        for (int value = 0; value <= 100; value += 20) {
            int y = TOP + plotHeight - value * plotHeight / 100;
            g.setColor(new Color(0xdddddd));
            g.drawLine(LEFT, y, LEFT + plotWidth, y);
            g.setColor(Color.DARK_GRAY);
            g.drawString(value + "%", LEFT - 45, y + 5);
        }
        g.drawString(xLabel, LEFT + plotWidth / 2 - 30, HEIGHT - 18);
        g.drawString("Simulated results", WIDTH - 140, 32);
        int series = 0;
        int legendX = LEFT;
        for (Map.Entry<String, ToDoubleFunction<LoadTest.Result>> line : lines.entrySet()) {
            List<Map.Entry<LoadTest.Scenario, Double>> points =
                    new ArrayList<>(
                            LoadTest.series(all, group, line.getValue()).entrySet());
            g.setColor(COLORS[series]);
            g.fillRect(legendX, 54, 14, 14);
            g.setColor(Color.DARK_GRAY);
            g.drawString(line.getKey(), legendX + 20, 66);
            legendX += 40 + g.getFontMetrics().stringWidth(line.getKey());
            int lastX = -1, lastY = -1;
            for (int i = 0; i < points.size(); i++) {
                int x =
                        points.size() == 1
                                ? LEFT + plotWidth / 2
                                : LEFT + 20 + i * (plotWidth - 40) / (points.size() - 1);
                if (series == 0) {
                    g.setColor(Color.DARK_GRAY);
                    g.drawString(
                            tick.apply(points.get(i).getKey()), x - 12, TOP + plotHeight + 22);
                }
                double value = points.get(i).getValue();
                if (Double.isNaN(value)) {
                    lastX = -1;
                    continue;
                }
                int y = TOP + plotHeight - (int) Math.round(value * plotHeight / 100);
                g.setColor(COLORS[series]);
                g.setStroke(new BasicStroke(2.5f));
                if (lastX >= 0) g.drawLine(lastX, lastY, x, y);
                g.fillOval(x - 4, y - 4, 8, 8);
                lastX = x;
                lastY = y;
            }
            series++;
        }
        g.dispose();
        ImageIO.write(image, "png", file.toFile());
    }
}
