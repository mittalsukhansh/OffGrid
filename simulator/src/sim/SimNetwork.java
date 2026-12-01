package sim;

import com.example.offgrid.MeshMessage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/** All simulated phones, the area they stand in, and a record of what happens to messages. */
public final class SimNetwork {
    /** A packet currently travelling between two phones; used for drawing. */
    public static final class InAir {
        public final SimNode from;
        public final SimNode to;
        public final String packetId;
        public final long start;
        public final long end;

        private InAir(SimNode from, SimNode to, String packetId, long start, long end) {
            this.from = from;
            this.to = to;
            this.packetId = packetId;
            this.start = start;
            this.end = end;
        }
    }

    public final SimSettings settings;
    public final Invariants invariants = new Invariants();
    final VirtualClock clock = new VirtualClock();
    final Random random;

    private final List<SimNode> nodes = new ArrayList<>();
    private final Map<String, SimNode> byAddress = new HashMap<>();
    private final Map<String, TrackedMessage> messages = new LinkedHashMap<>();
    private final Map<String, String> receiptIds = new HashMap<>();
    private final Set<InAir> inAir = new LinkedHashSet<>();
    private final Map<Long, List<SimNode>> grid = new HashMap<>();
    private final Map<SimNode, List<SimNode>> neighbourCache = new HashMap<>();
    private double gridRange = -1;
    private Consumer<String> log = line -> {};

    public long packetTransfers;
    public long inventoryTransfers;
    public long failedSessions;
    public long floodDrops;

    public SimNetwork(SimSettings settings, long seed) {
        this.settings = settings;
        random = new Random(seed);
    }

    public void onLog(Consumer<String> listener) {
        log = listener;
    }

    public long now() {
        return clock.now();
    }

    /** Advances simulated time. */
    public void run(long durationMs) {
        clock.runUntil(clock.now() + durationMs);
    }

    /** Schedules work, such as a user pressing send, at a later simulated time. */
    public void later(long delayMs, Runnable task) {
        clock.after(delayMs, task);
    }

    // ------------------------------------------------------------------
    // Phones and links
    // ------------------------------------------------------------------

    public SimNode addNode(double x, double y) {
        SimNode node = new SimNode(this, nodes.size(), x, y);
        nodes.add(node);
        byAddress.put(node.address, node);
        topologyChanged();
        return node;
    }

    public List<SimNode> nodes() {
        return Collections.unmodifiableList(nodes);
    }

    SimNode node(String address) {
        return byAddress.get(address);
    }

    public void move(SimNode node, double x, double y) {
        node.position(x, y);
        topologyChanged();
    }

    public void setOnline(SimNode node, boolean online) {
        if (node.online() == online) return;
        node.setOnline(online);
        invariants.forgetNeighbour(node.address);
        topologyChanged();
        log.accept(name(node.index) + (online ? " switched on" : " switched off"));
    }

    /** Call after changing positions or {@link SimSettings#range}. */
    public void topologyChanged() {
        gridRange = -1;
        neighbourCache.clear();
    }

    private static long cell(long column, long row) {
        return (column << 32) ^ (row & 0xffffffffL);
    }

    private boolean inRange(SimNode a, SimNode b) {
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        return dx * dx + dy * dy <= settings.range * settings.range;
    }

    /** Switched-on phones within range of a switched-on phone. */
    public List<SimNode> neighbours(SimNode node) {
        if (gridRange != settings.range) {
            grid.clear();
            neighbourCache.clear();
            gridRange = settings.range;
            for (SimNode each : nodes)
                grid.computeIfAbsent(
                                cell(
                                        (long) Math.floor(each.x() / gridRange),
                                        (long) Math.floor(each.y() / gridRange)),
                                k -> new ArrayList<>())
                        .add(each);
        }
        List<SimNode> cached = neighbourCache.get(node);
        if (cached != null) return cached;
        List<SimNode> found = new ArrayList<>();
        if (node.online()) {
            long column = (long) Math.floor(node.x() / gridRange);
            long row = (long) Math.floor(node.y() / gridRange);
            for (long dx = -1; dx <= 1; dx++)
                for (long dy = -1; dy <= 1; dy++)
                    for (SimNode other :
                            grid.getOrDefault(
                                    cell(column + dx, row + dy), Collections.emptyList()))
                        if (other != node && other.online() && inRange(node, other))
                            found.add(other);
        }
        neighbourCache.put(node, found);
        return found;
    }

    boolean linked(SimNode from, String toAddress) {
        SimNode to = byAddress.get(toAddress);
        return to != null && from.online() && to.online() && inRange(from, to);
    }

    /** Made-up signal strength: weaker when further away. */
    int signal(SimNode a, SimNode b) {
        double distance = Math.hypot(a.x() - b.x(), a.y() - b.y());
        return (int) Math.round(-40 - 50 * distance / settings.range);
    }

    /** Fewest hops from {@code source} to every phone, or -1 where there is no path. */
    public int[] hopsFrom(SimNode source) {
        int[] hops = new int[nodes.size()];
        Arrays.fill(hops, -1);
        hops[source.index] = 0;
        ArrayDeque<SimNode> frontier = new ArrayDeque<>();
        frontier.add(source);
        while (!frontier.isEmpty()) {
            SimNode current = frontier.poll();
            for (SimNode next : neighbours(current))
                if (hops[next.index] < 0) {
                    hops[next.index] = hops[current.index] + 1;
                    frontier.add(next);
                }
        }
        return hops;
    }

    // ------------------------------------------------------------------
    // Messages
    // ------------------------------------------------------------------

    public static String name(int index) {
        return index < 26 ? "Phone " + (char) ('A' + index) : "Phone " + (index + 1);
    }

    public TrackedMessage sendPrivate(SimNode from, SimNode to, int hopLimit) {
        if (from == to) throw new IllegalArgumentException("Choose two different phones");
        return track(from, to.index, from.newPrivate(to, hopLimit), hopLimit);
    }

    public TrackedMessage broadcast(SimNode from, int hopLimit) {
        return track(from, -1, from.newPublic("Broadcast", hopLimit), hopLimit);
    }

    private TrackedMessage track(SimNode from, int to, MeshMessage message, int hopLimit) {
        TrackedMessage tracked =
                new TrackedMessage(message.getMessageId(), from.index, to, hopLimit, now());
        int[] hops = hopsFrom(from);
        for (int i = 0; i < hops.length; i++)
            if (hops[i] > 0 && hops[i] <= hopLimit) tracked.reachable.add(i);
        messages.put(tracked.id, tracked);
        log.accept(
                name(from.index)
                        + (to < 0 ? " broadcast a message" : " sent a message to " + name(to)));
        from.submit(message);
        if (to >= 0 && settings.resend) resendLater(tracked, settings.resendFirstMs);
        return tracked;
    }

    /**
     * End-to-end resending: while no receipt has arrived, the sender creates the same message as a
     * new packet, which gets a fresh lifetime and forwarding allowance. The recipient shows the
     * message once.
     */
    private void resendLater(TrackedMessage tracked, long gap) {
        clock.after(
                gap,
                () -> {
                    if (tracked.receiptAt >= 0
                            || now() - tracked.sentAt >= settings.resendGiveUpMs) return;
                    SimNode from = nodes.get(tracked.from);
                    if (from.online()) {
                        MeshMessage again =
                                from.newPrivate(nodes.get(tracked.to), tracked.hopLimit);
                        tracked.attempts.add(again.getMessageId());
                        messages.put(again.getMessageId(), tracked);
                        log.accept(
                                name(tracked.from)
                                        + " sent it again (attempt "
                                        + tracked.attempts.size()
                                        + ")");
                        from.submit(again);
                    }
                    resendLater(tracked, Math.min(gap * 2, settings.resendMaxGapMs));
                });
    }

    /** Hop limit for the receipt of a message: never lower than the app's default. */
    int receiptHops(String messageId) {
        TrackedMessage tracked = messages.get(messageId);
        boolean improved = settings.resend || settings.relay != SimSettings.Relay.APP;
        return improved && tracked != null
                ? Math.max(MeshMessage.DEFAULT_TTL, tracked.hopLimit)
                : MeshMessage.DEFAULT_TTL;
    }

    public Map<String, TrackedMessage> messages() {
        return Collections.unmodifiableMap(messages);
    }

    public Set<InAir> inAir() {
        return Collections.unmodifiableSet(inAir);
    }

    InAir startTransfer(SimNode from, String to, String packetId, long airtime) {
        InAir transfer = new InAir(from, node(to), packetId, now(), now() + airtime);
        inAir.add(transfer);
        return transfer;
    }

    void endTransfer(InAir transfer) {
        if (transfer != null) inAir.remove(transfer);
    }

    void transferred(SimNode from, String to, MeshMessage packet) {
        packetTransfers++;
        invariants.transfer(
                from.address,
                to,
                packet.getMessageId(),
                packet.getTtl(),
                now(),
                settings.relay == SimSettings.Relay.APP);
        TrackedMessage tracked = messages.get(packet.getMessageId());
        if (tracked != null) tracked.transfers++;
        if (tracked != null)
            log.accept(name(from.index) + " forwarded to " + name(node(to).index));
        else if (packet.isAcknowledgement())
            log.accept(
                    name(from.index) + " passed a receipt to " + name(node(to).index));
    }

    void delivered(String messageId, SimNode at, int ttlOnArrival) {
        TrackedMessage tracked = messages.get(messageId);
        if (tracked == null) return;
        if (!tracked.isBroadcast() && tracked.to != at.index) return;
        // A resent copy of a message that is already shown changes nothing.
        if (tracked.deliveredAt.putIfAbsent(at.index, now()) != null) return;
        int hops = tracked.hopLimit - ttlOnArrival + 1;
        tracked.maxHops = Math.max(tracked.maxHops, hops);
        log.accept(name(at.index) + " received the message after " + hops + " hop(s)");
    }

    void receiptFor(String receiptId, String originalId) {
        receiptIds.put(receiptId, originalId);
    }

    String confirms(String receiptId) {
        return receiptIds.get(receiptId);
    }

    /** True if {@code packetId} is a delivery receipt for {@code message}. */
    public boolean isReceiptFor(String packetId, TrackedMessage message) {
        return message.attempts.contains(receiptIds.get(packetId));
    }

    void receipt(String messageId) {
        TrackedMessage tracked = messages.get(messageId);
        if (tracked == null || tracked.receiptAt >= 0) return;
        tracked.receiptAt = now();
        for (String attempt : tracked.attempts)
            if (!attempt.equals(messageId)) nodes.get(tracked.from).drop(attempt);
        log.accept(name(tracked.from) + " got the delivery receipt");
    }
}
