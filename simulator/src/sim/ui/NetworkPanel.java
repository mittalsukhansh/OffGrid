package sim.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import sim.SimNetwork;
import sim.SimNode;
import sim.TrackedMessage;

/** Draws the phones, their links and the packets in the air, and handles the mouse. */
final class NetworkPanel extends JPanel {
    /** Size of the simulated area; the drawing scales to fit the window. */
    static final int WORLD_WIDTH = 900;

    static final int WORLD_HEIGHT = 620;

    static final Color IDLE = Color.WHITE;
    static final Color HOLDING = new Color(0xffc266);
    static final Color RECEIVED = new Color(0x8fd694);
    static final Color OFF = new Color(0xc4c4c4);
    static final Color SENDER = new Color(0x1f6feb);
    static final Color RECIPIENT = new Color(0x8250df);
    static final Color MESSAGE_DOT = new Color(0x1f6feb);
    static final Color RECEIPT_DOT = new Color(0x1a7f37);
    static final Color OTHER_DOT = new Color(0x9a9a9a);

    /** What the window needs to know about mouse actions. */
    interface Actions {
        void chooseSender(SimNode node);

        void chooseRecipient(SimNode node);

        void toggle(SimNode node);
    }

    private final Actions actions;
    private SimNetwork network;
    private SimNode sender;
    private SimNode recipient;
    private TrackedMessage message;
    private SimNode dragged;

    NetworkPanel(Actions actions) {
        this.actions = actions;
        setBackground(new Color(0xf7f8fa));
        setPreferredSize(new Dimension(WORLD_WIDTH, WORLD_HEIGHT));
        MouseAdapter mouse =
                new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent event) {
                        SimNode node = at(event.getX(), event.getY());
                        if (node == null) return;
                        if (event.isShiftDown()) actions.toggle(node);
                        else if (SwingUtilities.isRightMouseButton(event))
                            actions.chooseRecipient(node);
                        else {
                            actions.chooseSender(node);
                            dragged = node;
                        }
                    }

                    @Override
                    public void mouseDragged(MouseEvent event) {
                        if (dragged == null) return;
                        double x = (event.getX() - offsetX()) / scale();
                        double y = (event.getY() - offsetY()) / scale();
                        network.move(
                                dragged,
                                Math.max(0, Math.min(WORLD_WIDTH, x)),
                                Math.max(0, Math.min(WORLD_HEIGHT, y)));
                        repaint();
                    }

                    @Override
                    public void mouseReleased(MouseEvent event) {
                        dragged = null;
                    }
                };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void show(SimNetwork value, SimNode from, SimNode to, TrackedMessage latest) {
        network = value;
        sender = from;
        recipient = to;
        message = latest;
        repaint();
    }

    private double scale() {
        return Math.min(getWidth() / (double) WORLD_WIDTH, getHeight() / (double) WORLD_HEIGHT);
    }

    private double offsetX() {
        return (getWidth() - WORLD_WIDTH * scale()) / 2;
    }

    private double offsetY() {
        return (getHeight() - WORLD_HEIGHT * scale()) / 2;
    }

    /** Circles shrink as the number of phones grows. */
    private int radius() {
        int count = network.nodes().size();
        return count <= 40 ? 15 : count <= 120 ? 11 : count <= 350 ? 7 : 4;
    }

    private SimNode at(int screenX, int screenY) {
        double x = (screenX - offsetX()) / scale();
        double y = (screenY - offsetY()) / scale();
        SimNode closest = null;
        double best = radius() + 4;
        for (SimNode node : network.nodes()) {
            double distance = Math.hypot(node.x() - x, node.y() - y);
            if (distance <= best) {
                closest = node;
                best = distance;
            }
        }
        return closest;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (network == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(offsetX(), offsetY());
        g.scale(scale(), scale());

        int range = (int) network.settings.range;
        for (SimNode node : network.nodes()) {
            if (node != sender && network.nodes().size() > 8) continue;
            if (!node.online()) continue;
            g.setColor(new Color(31, 111, 235, 18));
            g.fillOval((int) node.x() - range, (int) node.y() - range, range * 2, range * 2);
            g.setColor(new Color(31, 111, 235, 70));
            g.drawOval((int) node.x() - range, (int) node.y() - range, range * 2, range * 2);
        }

        g.setColor(new Color(0xb8c0cc));
        g.setStroke(new BasicStroke(1.5f));
        for (SimNode node : network.nodes())
            for (SimNode other : network.neighbours(node))
                if (node.index < other.index)
                    g.drawLine(
                            (int) node.x(), (int) node.y(), (int) other.x(), (int) other.y());

        for (SimNetwork.InAir packet : network.inAir()) {
            double span = Math.max(1, packet.end - packet.start);
            double t = Math.min(1, Math.max(0, (network.now() - packet.start) / span));
            double x = packet.from.x() + t * (packet.to.x() - packet.from.x());
            double y = packet.from.y() + t * (packet.to.y() - packet.from.y());
            boolean isMessage = message != null && message.attempts.contains(packet.packetId);
            boolean isReceipt =
                    !isMessage
                            && message != null
                            && network.isReceiptFor(packet.packetId, message);
            g.setColor(isMessage ? MESSAGE_DOT : isReceipt ? RECEIPT_DOT : OTHER_DOT);
            int size =
                    isMessage || isReceipt
                            ? Math.max(8, radius() - 1)
                            : Math.max(4, radius() / 2);
            g.fillOval((int) x - size / 2, (int) y - size / 2, size, size);
        }

        int radius = radius();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, radius >= 15 ? 13 : 10));
        FontMetrics metrics = g.getFontMetrics();
        for (SimNode node : network.nodes()) {
            int x = (int) node.x();
            int y = (int) node.y();
            Color fill = IDLE;
            if (!node.online()) fill = OFF;
            else if (message != null && message.deliveredAt.containsKey(node.index))
                fill = RECEIVED;
            else if (message != null && node.holds(message)) fill = HOLDING;
            g.setColor(fill);
            boolean marked = node == sender || node == recipient;
            // The sender and recipient stay visible in large layouts.
            int r = marked ? Math.max(radius, 9) : radius;
            g.fillOval(x - r, y - r, r * 2, r * 2);
            g.setColor(node == sender ? SENDER : node == recipient ? RECIPIENT : Color.GRAY);
            g.setStroke(new BasicStroke(marked ? 4f : radius < 7 ? 1f : 1.5f));
            g.drawOval(x - r, y - r, r * 2, r * 2);
            if (radius < 11) continue;
            g.setColor(Color.BLACK);
            String label = SimNetwork.name(node.index).substring("Phone ".length());
            g.drawString(label, x - metrics.stringWidth(label) / 2, y + 4);
            if (!node.online()) g.drawString("off", x - 8, y + r + 14);
        }
        g.dispose();
    }
}
