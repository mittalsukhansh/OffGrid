package sim.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import sim.SimNetwork;
import sim.SimNode;
import sim.SimSettings;
import sim.TrackedMessage;

/**
 * The visual demo. The simulation and the window both run on Swing's event thread, so the
 * single-thread rule of the app's relay code holds without any locks.
 */
public final class SimulatorApp implements NetworkPanel.Actions {
    private static final int FRAME_MS = 33;
    private static final int[] SPEEDS = {1, 2, 5, 10, 30};
    private static final long LIFETIME_MS = 10 * 60_000L;
    private static final int MAX_PHONES = 1000;

    private final JPanel root = new JPanel(new BorderLayout(8, 8));
    private final NetworkPanel canvas = new NetworkPanel(this);
    private final JLabel senderLabel = new JLabel();
    private final JLabel recipientLabel = new JLabel();
    private final JTextArea status = new JTextArea(6, 28);
    private final JTextArea log = new JTextArea(5, 28);
    private final JSlider loss = new JSlider(0, 90, 0);
    private final JSlider range = new JSlider(20, 300, 170);
    private final JLabel lossLabel = new JLabel();
    private final JLabel rangeLabel = new JLabel();
    private final JSpinner hopLimit = new JSpinner(new SpinnerNumberModel(7, 1, 15, 1));
    private final JComboBox<String> speed =
            new JComboBox<>(new String[] {"1x", "2x", "5x", "10x", "30x"});
    private final JButton pause = new JButton("Pause");
    private final Random placement = new Random(11);
    private final JSpinner phoneCount =
            new JSpinner(new SpinnerNumberModel(30, 2, MAX_PHONES, 1));
    private final JComboBox<String> method =
            new JComboBox<>(new String[] {"App relay", "Flooding"});
    private final JCheckBox resend = new JCheckBox("Resend until receipt");

    private SimNetwork network;
    private SimNode sender;
    private SimNode recipient;
    private TrackedMessage message;
    private boolean paused;

    private SimulatorApp() {
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 8));
        add(controls, heading("Send a message"));
        add(controls, senderLabel);
        add(controls, recipientLabel);
        add(controls, row(button("Send private", this::sendPrivate),
                button("Broadcast", this::broadcast)));
        add(controls, heading("Delivery"));
        add(controls, row(new JLabel("Forwarding"), method));
        add(controls, resend);
        add(controls, heading("Radio"));
        add(controls, lossLabel);
        add(controls, loss);
        add(controls, rangeLabel);
        add(controls, range);
        add(controls, row(new JLabel("Hop limit"), hopLimit));
        add(controls, heading("Time"));
        speed.setSelectedIndex(0);
        add(controls, row(pause, speed));
        add(controls, heading("Layout"));
        phoneCount.setEditor(new JSpinner.NumberEditor(phoneCount, "#"));
        // Pressing Enter in the box builds the layout.
        ((JSpinner.DefaultEditor) phoneCount.getEditor())
                .getTextField()
                .addActionListener(e -> newLayout());
        add(controls, row(new JLabel("Phones (type it)"), phoneCount));
        add(controls, row(button("New layout", this::newLayout),
                button("Add these", this::addPhones)));
        add(controls, row(button("A - B - C", this::threePhones), new JLabel()));
        add(controls, heading("Latest message"));
        status.setEditable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        add(controls, new JScrollPane(status));
        add(controls, heading("Events"));
        log.setEditable(false);
        add(controls, new JScrollPane(log));

        JLabel help =
                new JLabel(
                        "  Left-click: sender (drag to move)    Right-click: recipient    "
                                + "Shift-click: switch a phone off or on");
        JPanel legend = row();
        legend.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 2));
        legend.add(swatch("Holding message", NetworkPanel.HOLDING));
        legend.add(swatch("Received", NetworkPanel.RECEIVED));
        legend.add(swatch("Off", NetworkPanel.OFF));
        legend.add(swatch("Sender ring", NetworkPanel.SENDER));
        legend.add(swatch("Recipient ring", NetworkPanel.RECIPIENT));
        legend.add(swatch("Message dot", NetworkPanel.MESSAGE_DOT));
        legend.add(swatch("Receipt dot", NetworkPanel.RECEIPT_DOT));
        legend.add(swatch("Other traffic", NetworkPanel.OTHER_DOT));
        JPanel bottom = new JPanel(new GridLayout(2, 1));
        bottom.add(help);
        bottom.add(legend);

        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(320, 600));
        side.add(controls, BorderLayout.CENTER);
        root.add(canvas, BorderLayout.CENTER);
        root.add(side, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        loss.addChangeListener(
                e -> {
                    network.settings.loss = loss.getValue() / 100.0;
                    refresh();
                });
        range.addChangeListener(
                e -> {
                    network.settings.range = range.getValue();
                    network.topologyChanged();
                    refresh();
                });
        resend.addActionListener(e -> network.settings.resend = resend.isSelected());
        method.addActionListener(e -> changeMethod());
        pause.addActionListener(
                e -> {
                    paused = !paused;
                    pause.setText(paused ? "Play" : "Pause");
                });
        threePhones();
    }

    // ------------------------------------------------------------------
    // Layouts
    // ------------------------------------------------------------------

    private void newNetwork() {
        SimSettings settings = new SimSettings();
        settings.loss = loss.getValue() / 100.0;
        settings.range = range.getValue();
        settings.relay =
                method.getSelectedIndex() == 1
                        ? SimSettings.Relay.FLOODING
                        : SimSettings.Relay.APP;
        settings.resend = resend.isSelected();
        // Slower than the load test so that packets are visible.
        settings.connectMs = 600;
        settings.frameMs = 220;
        network = new SimNetwork(settings, 7);
        network.onLog(this::record);
        message = null;
        log.setText("");
    }

    private void threePhones() {
        range.setValue(170);
        newNetwork();
        sender = network.addNode(300, 310);
        network.addNode(450, 310);
        recipient = network.addNode(600, 310);
        start();
    }

    /** The number typed in the box, or null if it is not a number in range. */
    private Integer typedCount() {
        try {
            phoneCount.commitEdit();
            return (Integer) phoneCount.getValue();
        } catch (java.text.ParseException e) {
            record("Type a number from 2 to " + MAX_PHONES);
            return null;
        }
    }

    private void newLayout() {
        Integer count = typedCount();
        if (count != null) layout(count);
    }

    /** A jittered grid, so that the phones spread out and mostly stay connected. */
    private void layout(int count) {
        double width = NetworkPanel.WORLD_WIDTH - 40;
        double height = NetworkPanel.WORLD_HEIGHT - 40;
        // A range that gives each phone about six neighbours.
        double reach = Math.sqrt(6 * width * height / (Math.PI * count));
        range.setValue((int) Math.max(25, Math.min(220, reach)));
        newNetwork();
        int columns = Math.max(1, (int) Math.round(Math.sqrt(count * width / height)));
        int rows = (count + columns - 1) / columns;
        Random random = new Random(5);
        for (int i = 0; i < count; i++) {
            double jitterX = random.nextDouble() * 0.5 - 0.25;
            double jitterY = random.nextDouble() * 0.5 - 0.25;
            network.addNode(
                    20 + (i % columns + 0.5 + jitterX) * width / columns,
                    20 + (i / columns + 0.5 + jitterY) * height / rows);
        }
        sender = network.nodes().get(0);
        recipient = farthestWithinHopLimit();
        start();
    }

    private SimNode farthestWithinHopLimit() {
        int[] hops = network.hopsFrom(sender);
        int best = 1;
        for (int i = 1; i < hops.length; i++)
            if (hops[i] > hops[best] && hops[i] <= (Integer) hopLimit.getValue()) best = i;
        return network.nodes().get(best);
    }

    private void start() {
        // Let the phones notice each other before the first message.
        network.run(8_000);
        refresh();
    }

    private void addPhones() {
        Integer count = typedCount();
        if (count == null) return;
        int room = MAX_PHONES - network.nodes().size();
        if (count > room) record("Limit of " + MAX_PHONES + " phones: adding " + room);
        for (int i = 0; i < Math.min(count, room); i++)
            network.addNode(
                    20 + placement.nextInt(NetworkPanel.WORLD_WIDTH - 40),
                    20 + placement.nextInt(NetworkPanel.WORLD_HEIGHT - 40));
        refresh();
    }

    /** Each phone keeps one kind of forwarding, so the same layout is built again. */
    private void changeMethod() {
        SimNetwork old = network;
        int from = sender.index;
        int to = recipient.index;
        newNetwork();
        for (SimNode node : old.nodes()) network.addNode(node.x(), node.y());
        for (SimNode node : old.nodes())
            if (!node.online()) network.setOnline(network.nodes().get(node.index), false);
        sender = network.nodes().get(from);
        recipient = network.nodes().get(to);
        start();
        record("Forwarding is now: " + method.getSelectedItem() + ". Messages were cleared.");
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    @Override
    public void chooseSender(SimNode node) {
        sender = node;
        refresh();
    }

    @Override
    public void chooseRecipient(SimNode node) {
        recipient = node;
        refresh();
    }

    @Override
    public void toggle(SimNode node) {
        network.setOnline(node, !node.online());
        refresh();
    }

    private void sendPrivate() {
        if (!sender.online()) record("Switch the sender on first");
        else if (sender == recipient) record("Choose a different recipient (right-click)");
        else message = network.sendPrivate(sender, recipient, (Integer) hopLimit.getValue());
        refresh();
    }

    private void broadcast() {
        if (!sender.online()) record("Switch the sender on first");
        else message = network.broadcast(sender, (Integer) hopLimit.getValue());
        refresh();
    }

    private void record(String line) {
        log.append(String.format("%6.1fs  %s%n", network.now() / 1000.0, line));
        if (log.getLineCount() > 200) {
            try {
                log.replaceRange("", 0, log.getLineEndOffset(0));
            } catch (javax.swing.text.BadLocationException e) {
                throw new IllegalStateException(e);
            }
        }
        log.setCaretPosition(log.getDocument().getLength());
    }

    private void tick() {
        if (paused) return;
        network.run((long) FRAME_MS * SPEEDS[speed.getSelectedIndex()]);
        refresh();
    }

    private void refresh() {
        if (network == null || sender == null) return;
        senderLabel.setText("Sender: " + SimNetwork.name(sender.index));
        recipientLabel.setText(
                "Recipient: "
                        + (recipient == null ? "none" : SimNetwork.name(recipient.index)));
        lossLabel.setText("Packet loss: " + loss.getValue() + "%");
        rangeLabel.setText("Radio range: " + range.getValue());
        String text = describe();
        if (!text.equals(status.getText())) status.setText(text);
        canvas.show(network, sender, recipient, message);
    }

    private String describe() {
        StringBuilder text = new StringBuilder();
        text.append(String.format("Simulated time: %.0f s%n", network.now() / 1000.0));
        if (message == null) return text.append("Nothing sent yet.").toString();
        long age = network.now() - message.sentAt;
        if (message.isBroadcast()) {
            text.append("Broadcast from ")
                    .append(SimNetwork.name(message.from))
                    .append(".\nReached ")
                    .append(message.deliveredAt.size())
                    .append(" of ")
                    .append(network.nodes().size() - 1)
                    .append(" other phones.\nLongest path used: ")
                    .append(message.maxHops)
                    .append(" hop(s).");
        } else if (message.delivered()) {
            text.append(
                    String.format(
                            "Delivered to %s after %.1f s and %d hop(s).%n",
                            SimNetwork.name(message.to),
                            (message.deliveredAt.get(message.to) - message.sentAt) / 1000.0,
                            message.maxHops));
            text.append(
                    message.receiptAt >= 0
                            ? "The sender has the receipt."
                            : "Receipt not back yet.");
        } else if (age
                > LIFETIME_MS
                        + (message.attempts.size() > 1 ? network.settings.resendGiveUpMs : 0)) {
            text.append("Not delivered. All lifetimes are over.");
        } else {
            text.append("Not delivered yet to ").append(SimNetwork.name(message.to)).append('.');
        }
        text.append("\nPacket transfers for this message: ").append(message.transfers);
        if (message.attempts.size() > 1)
            text.append("\nTimes sent: ").append(message.attempts.size());
        return text.toString();
    }

    // ------------------------------------------------------------------
    // Window helpers
    // ------------------------------------------------------------------

    private static void add(JPanel column, JComponent item) {
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(item);
        column.add(Box.createVerticalStrut(3));
    }

    private static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 14f));
        label.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        return label;
    }

    private static JPanel row(JComponent... items) {
        JPanel panel = new JPanel(new GridLayout(1, Math.max(1, items.length), 6, 0));
        for (JComponent item : items) panel.add(item);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return panel;
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    private static JLabel swatch(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setIcon(
                new javax.swing.Icon() {
                    @Override
                    public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
                        g.setColor(color);
                        g.fillRect(x, y, 12, 12);
                        g.setColor(Color.GRAY);
                        g.drawRect(x, y, 12, 12);
                    }

                    @Override
                    public int getIconWidth() {
                        return 13;
                    }

                    @Override
                    public int getIconHeight() {
                        return 13;
                    }
                });
        return label;
    }

    private static void layoutTree(Container container) {
        container.doLayout();
        for (Component child : container.getComponents())
            if (child instanceof Container) layoutTree((Container) child);
    }

    private void save(File file) throws IOException {
        BufferedImage image =
                new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        root.printAll(g);
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    /**
     * Plays the relay demo without opening a window and saves pictures of it. Used to check the
     * screen and to produce images for a report.
     */
    private static void snapshots(File folder) throws IOException {
        if (!folder.isDirectory() && !folder.mkdirs())
            throw new IOException("Cannot create " + folder);
        SimulatorApp app = new SimulatorApp();
        app.root.setSize(1240, 780);
        layoutTree(app.root);
        SimNode relay = app.network.nodes().get(1);

        app.toggle(relay);
        app.sendPrivate();
        app.network.run(20_000);
        app.refresh();
        layoutTree(app.root);
        app.save(new File(folder, "demo-relay-off.png"));

        app.toggle(relay);
        app.network.run(60_000);
        app.refresh();
        layoutTree(app.root);
        app.save(new File(folder, "demo-delivered.png"));

        app.layout(30);
        app.broadcast();
        app.network.run(4_000);
        app.refresh();
        layoutTree(app.root);
        app.save(new File(folder, "demo-30-phones.png"));
        System.out.println(app.describe());

        app.method.setSelectedIndex(1);
        app.resend.setSelected(true);
        app.phoneCount.setValue(500);
        app.newLayout();
        app.broadcast();
        app.network.run(8_000);
        app.refresh();
        layoutTree(app.root);
        app.save(new File(folder, "demo-500-phones.png"));
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("--snapshots")) {
            System.setProperty("java.awt.headless", "true");
            snapshots(new File(args[1]));
            return;
        }
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        SwingUtilities.invokeLater(
                () -> {
                    SimulatorApp app = new SimulatorApp();
                    JFrame frame = new JFrame("OffGrid mesh simulator");
                    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    frame.setContentPane(app.root);
                    frame.setSize(1240, 780);
                    frame.setMinimumSize(new Dimension(900, 700));
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    new Timer(FRAME_MS, e -> app.tick()).start();
                });
    }
}
