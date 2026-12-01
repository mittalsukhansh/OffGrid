package sim;

import com.example.offgrid.mesh.MeshConfig;
import com.example.offgrid.mesh.relay.RelayScheduler;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rules the relay logic must never break. They are checked from the outside, by watching what the
 * scheduler asks the simulated radio and storage to do.
 */
public final class Invariants {
    public static final String SESSIONS = "More than 3 sends at once from one phone";
    public static final String BATCH = "More than 20 packets in one connection";
    public static final String FORWARDS = "One phone forwarded a packet more than 6 times";
    public static final String PER_PEER = "One phone sent a packet to one neighbour more than 3 times";
    public static final String QUEUE = "Relay queue grew beyond 200 packets";
    public static final String HOPS = "Packet sent with no hops left";
    public static final String EXPIRED = "Packet sent after its 10 minute lifetime";
    public static final String ERRORS = "Relay scheduler reported an error";

    private final Map<String, Integer> violations = new LinkedHashMap<>();
    private final Map<String, Integer> perPacket = new HashMap<>();
    private final Map<String, Map<String, Integer>> perPeer = new HashMap<>();
    private final Map<String, Long> firstStored = new HashMap<>();
    private long checks;

    Invariants() {
        for (String rule :
                new String[] {
                    SESSIONS, BATCH, FORWARDS, PER_PEER, QUEUE, HOPS, EXPIRED, ERRORS
                }) violations.put(rule, 0);
    }

    private void check(String rule, boolean holds) {
        checks++;
        if (!holds) violations.merge(rule, 1, Integer::sum);
    }

    void session(int activeSessions, int batchSize) {
        check(SESSIONS, activeSessions <= RelayScheduler.MAX_CONNECTIONS);
        check(BATCH, batchSize <= RelayScheduler.MAX_BATCH);
    }

    void stored(String phone, String packet, long now) {
        firstStored.putIfAbsent(phone + packet, now);
    }

    /** {@code appCaps} is false for routers that do not claim the app's forwarding caps. */
    void transfer(
            String phone, String neighbour, String packet, int ttl, long now, boolean appCaps) {
        check(HOPS, ttl >= 1);
        if (appCaps) {
            int total = perPacket.merge(phone + packet, 1, Integer::sum);
            check(FORWARDS, total <= RelayScheduler.MAX_FORWARDS);
            int toNeighbour =
                    perPeer.computeIfAbsent(phone + "|" + neighbour, k -> new HashMap<>())
                            .merge(packet, 1, Integer::sum);
            check(PER_PEER, toNeighbour <= RelayScheduler.MAX_FORWARDS_PER_PEER);
        }
        Long stored = firstStored.get(phone + packet);
        check(EXPIRED, stored != null && now - stored <= MeshConfig.PENDING_TTL_MS);
    }

    void queue(int size) {
        check(QUEUE, size <= RelayScheduler.MAX_QUEUE);
    }

    void error() {
        check(ERRORS, false);
    }

    /**
     * A phone that goes away is forgotten by its neighbours, which resets the per-neighbour
     * allowance in the app. The same reset is applied here.
     */
    void forgetNeighbour(String address) {
        perPeer.keySet()
                .removeIf(key -> key.startsWith(address + "|") || key.endsWith("|" + address));
    }

    public Map<String, Integer> violations() {
        return violations;
    }

    public int totalViolations() {
        int total = 0;
        for (int count : violations.values()) total += count;
        return total;
    }

    public long checks() {
        return checks;
    }
}
