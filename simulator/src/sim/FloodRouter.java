package sim;

import com.example.offgrid.MeshMessage;
import com.example.offgrid.mesh.MeshConfig;
import com.example.offgrid.mesh.relay.RelayScheduler;
import com.example.offgrid.mesh.storage.MeshStorage;
import com.example.offgrid.mesh.transport.MeshTransport;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Flooding (also called epidemic routing), written for the simulator as an alternative to the app.
 *
 * <p>Every packet is offered to every neighbour, and offered again after a growing pause, until
 * its lifetime ends or this phone learns that the neighbour has it. There is no cap on how often a
 * packet is forwarded. The radio limits stay the same as the app's: 3 connections, 20 packets per
 * connection, a queue of 200 and a 10 minute lifetime.
 */
final class FloodRouter implements Router {
    private static final long RETRY_MS = 30_000;
    private static final long RETRY_MAX_MS = 240_000;
    private static final int MAX_KNOWN_PER_PEER = 500;

    private static final class Item {
        final MeshMessage message;
        final long addedAt;
        int forwards;
        /** Neighbour address to what has been tried there. */
        final Map<String, Offer> offers = new HashMap<>();

        Item(MeshMessage message, long addedAt, int forwards) {
            this.message = message;
            this.addedAt = addedAt;
            this.forwards = forwards;
        }
    }

    private static final class Offer {
        int times;
        long nextAt;
    }

    private static final class Peer {
        final String address;
        long lastSeen;
        long lastServed;
        long backoffUntil;
        int failures;
        /** Packets this neighbour is known to hold. */
        final Set<String> has = new LinkedHashSet<>();

        Peer(String address) {
            this.address = address;
        }

        void knows(String id) {
            has.add(id);
            if (has.size() > MAX_KNOWN_PER_PEER) has.remove(has.iterator().next());
        }
    }

    private final RelayScheduler.Timer timer;
    private final MeshStorage storage;
    private final MeshTransport transport;
    private final Function<MeshMessage, byte[]> encoder;
    private final Map<String, Item> queue = new LinkedHashMap<>();
    private final Map<String, Peer> peers = new LinkedHashMap<>();
    private final Map<String, Object> sessions = new HashMap<>();
    private final Runnable pass = this::connect;
    private boolean active;
    private boolean scheduled;
    private long scheduledAt;

    FloodRouter(
            RelayScheduler.Timer timer,
            MeshStorage storage,
            MeshTransport transport,
            Function<MeshMessage, byte[]> encoder) {
        this.timer = timer;
        this.storage = storage;
        this.transport = transport;
        this.encoder = encoder;
    }

    @Override
    public void start() {
        active = true;
        schedule(0);
    }

    @Override
    public void pause() {
        active = false;
        scheduled = false;
        timer.cancel(pass);
        sessions.clear();
        transport.cancelSends();
        peers.clear();
    }

    @Override
    public void add(MeshStorage.Pending pending) {
        if (pending == null || queue.containsKey(pending.message.getMessageId())) return;
        long remaining = pending.expiresAtMs - timer.wall();
        if (remaining <= 0) return;
        queue.put(
                pending.message.getMessageId(),
                new Item(
                        pending.message,
                        timer.elapsed() - (MeshConfig.PENDING_TTL_MS - remaining),
                        pending.forwardCount));
        while (queue.size() > RelayScheduler.MAX_QUEUE) {
            String oldest = queue.keySet().iterator().next();
            storage.discard(oldest, "FAILED");
            queue.remove(oldest);
        }
    }

    @Override
    public void remove(String id) {
        queue.remove(id);
    }

    @Override
    public boolean contains(String id) {
        return queue.containsKey(id);
    }

    @Override
    public void reconcile(Collection<String> storedIds) {
        queue.keySet().retainAll(new HashSet<>(storedIds));
    }

    @Override
    public void peerSeen(String address, int rssi) {
        Peer peer = peers.computeIfAbsent(address, Peer::new);
        peer.lastSeen = timer.elapsed();
        if (!queue.isEmpty() && !sessions.containsKey(address)) schedule(0);
    }

    @Override
    public void receivedFrom(String address, String id) {
        Peer peer = peers.get(address);
        if (peer != null) peer.knows(id);
    }

    @Override
    public void inventory(String address, String identity, Collection<String> ids) {
        Peer peer = peers.get(address);
        if (peer != null) for (String id : ids) peer.knows(id);
    }

    @Override
    public List<String> inventoryIds(int cursor, int limit) {
        List<String> all = new ArrayList<>(queue.keySet());
        List<String> page = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, all.size()); i++)
            page.add(all.get((cursor + i) % all.size()));
        return page;
    }

    /** Flooding does not wait for the inventory handshake. */
    @Override
    public void inventoryReady(Predicate<String> ready) {}

    @Override
    public void maintenance() {
        long now = timer.elapsed();
        peers.values()
                .removeIf(
                        peer ->
                                now - peer.lastSeen > RelayScheduler.PEER_TIMEOUT_MS
                                        && !sessions.containsKey(peer.address));
        for (String id : new ArrayList<>(queue.keySet()))
            if (now - queue.get(id).addedAt >= MeshConfig.PENDING_TTL_MS) {
                storage.discard(id, "EXPIRED");
                queue.remove(id);
            }
        schedule(0);
    }

    @Override
    public void schedule(long delayMs) {
        if (!active) return;
        long due = timer.elapsed() + Math.max(0, delayMs);
        if (scheduled && scheduledAt <= due) return;
        if (scheduled) timer.cancel(pass);
        scheduled = true;
        scheduledAt = due;
        timer.schedule(pass, Math.max(0, delayMs));
    }

    private boolean wanted(Peer peer, String id) {
        Item item = queue.get(id);
        if (item == null || peer.has.contains(id)) return false;
        if (timer.elapsed() - item.addedAt >= MeshConfig.PENDING_TTL_MS) return false;
        Offer offer = item.offers.get(peer.address);
        return offer == null || timer.elapsed() >= offer.nextAt;
    }

    /** Receipts go first, then packets this neighbour has been offered least often. */
    private List<MeshTransport.Packet> batchFor(Peer peer) {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<String, Item> entry : queue.entrySet())
            if (wanted(peer, entry.getKey())) items.add(entry.getValue());
        items.sort(
                Comparator.<Item>comparingInt(item -> item.message.isAcknowledgement() ? 0 : 1)
                        .thenComparingInt(
                                item -> {
                                    Offer offer = item.offers.get(peer.address);
                                    return offer == null ? 0 : offer.times;
                                }));
        List<MeshTransport.Packet> batch = new ArrayList<>();
        for (Item item : items) {
            if (batch.size() >= RelayScheduler.MAX_BATCH) break;
            byte[] bytes = encoder.apply(item.message);
            if (bytes.length <= transport.maxPacketBytes(peer.address))
                batch.add(new MeshTransport.Packet(item.message.getMessageId(), bytes));
        }
        return batch;
    }

    private void connect() {
        scheduled = false;
        if (!active || queue.isEmpty()) return;
        long now = timer.elapsed();
        List<Peer> candidates = new ArrayList<>();
        for (Peer peer : peers.values())
            if (!sessions.containsKey(peer.address)
                    && now - peer.lastSeen <= RelayScheduler.PEER_FRESH_MS
                    && now >= peer.backoffUntil) candidates.add(peer);
        // Longest waiting first, so that no neighbour is left out.
        candidates.sort(Comparator.comparingLong(peer -> peer.lastServed));
        for (Peer peer : candidates) {
            if (sessions.size() >= RelayScheduler.MAX_CONNECTIONS) break;
            List<MeshTransport.Packet> batch = batchFor(peer);
            if (batch.isEmpty()) continue;
            Object session = new Object();
            sessions.put(peer.address, session);
            peer.lastServed = now + 1;
            transport.send(peer.address, batch, listener(peer, session));
        }
    }

    private MeshTransport.SendListener listener(Peer peer, Object session) {
        return new MeshTransport.SendListener() {
            private int sent;

            private boolean current() {
                return active && sessions.get(peer.address) == session;
            }

            @Override
            public boolean isCancelled() {
                return !current();
            }

            @Override
            public boolean shouldSend(String id) {
                return current() && wanted(peer, id);
            }

            @Override
            public void onForwarded(String id) {
                Item item = queue.get(id);
                if (!current() || item == null) return;
                Offer offer = item.offers.computeIfAbsent(peer.address, k -> new Offer());
                offer.times++;
                sent++;
                offer.nextAt =
                        timer.elapsed()
                                + Math.min(
                                        RETRY_MAX_MS,
                                        RETRY_MS << Math.min(offer.times - 1, 3));
                storage.forwarded(id, ++item.forwards);
            }

            @Override
            public void onComplete(String failure, boolean incompatible) {
                if (!current()) return;
                sessions.remove(peer.address);
                // As in the app, a connection that got something through is not penalised.
                if (failure == null || sent > 0) {
                    peer.failures = 0;
                    peer.backoffUntil = 0;
                } else {
                    peer.failures++;
                    peer.backoffUntil =
                            timer.elapsed()
                                    + Math.min(60_000L, 2_000L << Math.min(peer.failures, 5));
                }
                FloodRouter.this.schedule(100);
            }
        };
    }
}
