package sim;

import com.example.offgrid.FloodGuard;
import com.example.offgrid.MeshMessage;
import com.example.offgrid.MessageCache;
import com.example.offgrid.PacketSecurity;
import com.example.offgrid.mesh.protocol.InventoryExchange;
import com.example.offgrid.mesh.relay.RelayScheduler;
import com.example.offgrid.mesh.transport.FrameCodec;
import com.example.offgrid.mesh.transport.MeshTransport;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * One simulated phone. Forwarding is done by the app's own {@link RelayScheduler}, or by {@link
 * FloodRouter} when chosen. Accepting a packet follows the app's MeshProtocol without signatures
 * or encryption, which need Android.
 */
public final class SimNode
        implements RelayScheduler.Timer, RelayScheduler.Listener, InventoryExchange.Link {
    /** Arbitrary fixed start, so runs with the same seed see the same wall-clock time. */
    private static final long WALL_BASE = 1_800_000_000_000L;

    private static final String FAKE_KEY = "A".repeat(87);
    private static final String FAKE_CIPHERTEXT = "A".repeat(40);

    public final int index;
    public final String address;
    final String id;
    private final SimNetwork network;
    private double x;
    private double y;
    private boolean online = true;

    final SimStorage storage = new SimStorage();
    final SimTransport transport;
    final FloodGuard flood = new FloodGuard(this::elapsed);
    final FrameCodec codec = new FrameCodec();
    private final MessageCache seen = new MessageCache();
    private final Router relay;
    private final InventoryExchange inventory;
    private final Map<Runnable, List<VirtualClock.Event>> timers = new IdentityHashMap<>();
    private final Map<MeshMessage, byte[]> encoded = new IdentityHashMap<>();

    SimNode(SimNetwork network, int index, double x, double y) {
        this.network = network;
        this.index = index;
        this.x = x;
        this.y = y;
        address = String.format("sim-%05d", index);
        id = String.format("%032x", index + 1);
        transport = new SimTransport(network, this);
        relay =
                network.settings.relay == SimSettings.Relay.FLOODING
                        ? new FloodRouter(this, storage, transport, this::encode)
                        : new AppRouter(
                                new RelayScheduler(this, storage, transport, this::encode, this));
        inventory = new InventoryExchange(id, this::elapsed, this);
        if (network.settings.inventory) relay.inventoryReady(inventory::ready);
        relay.start();
        network.clock.after(network.random.nextInt(500), this::tick);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public boolean online() {
        return online;
    }

    /** Packets this phone is currently holding for forwarding. */
    public int queued() {
        return storage.pendingCount();
    }

    /** True if this phone is carrying any attempt of the message. */
    public boolean holds(TrackedMessage message) {
        for (String attempt : message.attempts)
            if (storage.pending(attempt) != null) return true;
        return false;
    }

    void position(double newX, double newY) {
        x = newX;
        y = newY;
    }

    void setOnline(boolean value) {
        if (online == value) return;
        online = value;
        if (online) {
            relay.start();
        } else {
            relay.pause();
            inventory.clear();
            codec.clear();
        }
    }

    private void tick() {
        if (online) {
            storage.expire(wall());
            refreshOutbox();
            relay.maintenance();
            seen.purgeExpired();
            network.invariants.queue(relay.inventoryIds(0, Integer.MAX_VALUE).size());
            for (SimNode neighbour : network.neighbours(this)) {
                relay.peerSeen(neighbour.address, network.signal(this, neighbour));
                if (network.settings.inventory) inventory.seen(neighbour.address);
            }
        }
        if (encoded.size() > 1000) encoded.clear();
        network.clock.after(network.settings.beaconMs, this::tick);
    }

    private byte[] encode(MeshMessage message) {
        return encoded.computeIfAbsent(message, MeshMessage::toBytes);
    }

    // ------------------------------------------------------------------
    // Sending and receiving
    // ------------------------------------------------------------------

    MeshMessage newPublic(String text, int hopLimit) {
        return MeshMessage.create(id, text, hopLimit);
    }

    MeshMessage newPrivate(SimNode target, int hopLimit) {
        return MeshMessage.createPrivate(
                MeshMessage.newId(id),
                id,
                target.id,
                FAKE_CIPHERTEXT,
                FAKE_KEY,
                hopLimit,
                wall());
    }

    void submit(MeshMessage message) {
        storage.save(message, message, true, message, wall());
        network.invariants.stored(address, message.getMessageId(), elapsed());
        relay.add(storage.pending(message.getMessageId()));
        seen.markSeen(message.getMessageId());
        relay.schedule(jitter());
    }

    /** Stops carrying a packet, for example an older attempt of a message already confirmed. */
    void drop(String messageId) {
        storage.discard(messageId, "DONE");
        relay.remove(messageId);
    }

    void receive(String from, byte[] bytes) {
        if (!online) return;
        if (network.settings.floodGuard && !flood.allowPacket(from, false)) {
            network.floodDrops++;
            return;
        }
        MeshMessage packet = MeshMessage.fromBytes(bytes);
        if (packet.getSenderId().equals(id)) return;
        if (!PacketSecurity.namespaced(packet))
            throw new IllegalStateException("Simulator produced an invalid packet");
        if (network.settings.floodGuard && !flood.allowSender(packet.getSenderId())) {
            network.floodDrops++;
            return;
        }
        if (packet.isInventory()) {
            inventory.receive(from, packet);
            return;
        }
        long now = wall();
        String messageId = packet.getMessageId();
        boolean forMe = id.equals(packet.getTargetId());
        if (packet.isPrivate() && forMe && storage.hasHistory(messageId)) {
            MeshMessage receipt = storage.cachedReceipt(packet, now);
            if (receipt == null) return;
            storage.save(receipt, null, false, receipt, now);
            accepted(from, messageId, receipt, null);
            return;
        }
        if (storage.replayed(messageId)) return;
        if (packet.isAcknowledgement() && forMe) {
            String confirmed = storage.confirmReceipt(packet, network.confirms(messageId), now);
            if (confirmed == null) return;
            seen.markSeen(messageId);
            network.receipt(confirmed);
            accepted(from, messageId, null, confirmed);
            return;
        }
        if (seen.hasSeen(messageId) || storage.known(messageId)) return;
        MeshMessage display = null;
        MeshMessage forward = packet.withDecrementedTtl();
        if (!forward.isRelayable()) forward = null;
        if (packet.isPublic()) {
            display = packet;
        } else if (packet.isPrivate() && forMe) {
            display = packet.withPlaintext("(simulated)");
            forward =
                    MeshMessage.createAcknowledgement(
                            MeshMessage.newId(id),
                            id,
                            packet.getSenderId(),
                            FAKE_CIPHERTEXT,
                            FAKE_KEY,
                            now);
            forward = withHopLimit(forward, network.receiptHops(messageId));
            network.receiptFor(forward.getMessageId(), messageId);
        }
        storage.save(packet, display, false, forward, now);
        seen.markSeen(messageId);
        if (display != null) network.delivered(messageId, this, packet.getTtl());
        accepted(from, messageId, forward, null);
    }

    /** The app always creates receipts with its default hop limit; this changes a copy. */
    private static MeshMessage withHopLimit(MeshMessage message, int hops) {
        if (hops == message.getTtl()) return message;
        try {
            return MeshMessage.fromJson(message.toJson().put("ttl", hops));
        } catch (org.json.JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void accepted(String from, String messageId, MeshMessage forward, String confirmed) {
        if (confirmed != null) relay.remove(confirmed);
        relay.receivedFrom(from, messageId);
        if (forward != null) {
            network.invariants.stored(address, forward.getMessageId(), elapsed());
            relay.add(storage.pending(forward.getMessageId()));
            relay.schedule(jitter());
        }
        refreshOutbox();
    }

    private void refreshOutbox() {
        List<String> ids = storage.pendingIds();
        relay.reconcile(ids);
        for (String pendingId : ids)
            if (!relay.contains(pendingId)) relay.add(storage.pending(pendingId));
    }

    private int jitter() {
        return 50 + network.random.nextInt(351);
    }

    // ------------------------------------------------------------------
    // RelayScheduler.Timer and RelayScheduler.Listener
    // ------------------------------------------------------------------

    @Override
    public long elapsed() {
        return network.clock.now();
    }

    @Override
    public long wall() {
        return WALL_BASE + network.clock.now();
    }

    @Override
    public void schedule(Runnable task, long delayMs) {
        VirtualClock.Event[] event = new VirtualClock.Event[1];
        event[0] =
                network.clock.after(
                        delayMs,
                        () -> {
                            List<VirtualClock.Event> waiting = timers.get(task);
                            if (waiting != null) {
                                waiting.remove(event[0]);
                                if (waiting.isEmpty()) timers.remove(task);
                            }
                            task.run();
                        });
        timers.computeIfAbsent(task, k -> new ArrayList<>()).add(event[0]);
    }

    @Override
    public void cancel(Runnable task) {
        List<VirtualClock.Event> waiting = timers.remove(task);
        if (waiting != null) for (VirtualClock.Event event : waiting) event.cancel();
    }

    @Override
    public void onPeerCount(int count) {}

    @Override
    public void onError(String message) {
        network.invariants.error();
    }

    // ------------------------------------------------------------------
    // InventoryExchange.Link
    // ------------------------------------------------------------------

    @Override
    public MeshMessage packet(String target, String body) {
        return MeshMessage.createInventory(id, target, body, FAKE_KEY);
    }

    @Override
    public void send(String peer, MeshMessage packet) {
        transport.sendInventory(
                peer, new MeshTransport.Packet(packet.getMessageId(), packet.toBytes()));
    }

    @Override
    public List<String> ids(int cursor, int count) {
        return relay.inventoryIds(cursor, count);
    }

    @Override
    public void authenticated(String peer, String identity, List<String> ids) {
        relay.inventory(peer, identity, ids);
        relay.schedule(0);
    }
}
