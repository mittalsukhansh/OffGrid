package sim;

import com.example.offgrid.MeshMessage;
import com.example.offgrid.mesh.MeshConfig;
import com.example.offgrid.mesh.storage.MeshStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** In-memory replacement for the app's encrypted database, one per simulated phone. */
final class SimStorage implements MeshStorage {
    private final Map<String, Pending> pending = new LinkedHashMap<>();
    private final Set<String> history = new HashSet<>();
    private final Set<String> replay = new HashSet<>();
    private final Map<String, MeshMessage> receipts = new HashMap<>();

    @Override
    public List<Pending> pending() {
        return new ArrayList<>(pending.values());
    }

    @Override
    public List<String> pendingIds() {
        return new ArrayList<>(pending.keySet());
    }

    @Override
    public Pending pending(String id) {
        return pending.get(id);
    }

    int pendingCount() {
        return pending.size();
    }

    @Override
    public boolean hasHistory(String id) {
        return history.contains(id);
    }

    @Override
    public boolean known(String id) {
        return history.contains(id) || pending.containsKey(id);
    }

    @Override
    public boolean replayed(String id) {
        return replay.contains(id);
    }

    @Override
    public boolean clockSafe(long now) {
        return true;
    }

    @Override
    public MeshMessage cachedReceipt(MeshMessage packet, long now) {
        return receipts.get(packet.getMessageId());
    }

    /**
     * The real app decrypts the receipt to learn which message it confirms. The simulator has no
     * encryption, so the caller passes that message ID as {@code originalId}.
     */
    @Override
    public String confirmReceipt(MeshMessage ack, String originalId, long now) {
        if (originalId == null || !history.contains(originalId)) return null;
        replay.add(ack.getMessageId());
        pending.remove(originalId);
        return originalId;
    }

    @Override
    public void save(
            MeshMessage wire, MeshMessage display, boolean outgoing, MeshMessage relay, long now) {
        replay.add(wire.getMessageId());
        if (display != null) {
            history.add(wire.getMessageId());
            if (!outgoing && relay != null && relay.isAcknowledgement())
                receipts.put(wire.getMessageId(), relay);
        }
        if (relay != null)
            pending.put(
                    relay.getMessageId(),
                    new Pending(relay, now, now + MeshConfig.PENDING_TTL_MS, 0));
    }

    @Override
    public void forwarded(String id, int count) {
        Pending old = pending.get(id);
        if (old != null)
            pending.put(id, new Pending(old.message, old.storedAtMs, old.expiresAtMs, count));
    }

    @Override
    public void discard(String id, String status) {
        pending.remove(id);
    }

    @Override
    public void expire(long now) {
        pending.values().removeIf(row -> row.expiresAtMs <= now);
    }

    @Override
    public void outgoingFailed(String id) {}
}
