package sim;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** What happened to one message that a simulated user sent. */
public final class TrackedMessage {
    public final String id;
    public final int from;
    /** Recipient index, or -1 for a broadcast. */
    public final int to;

    public final int hopLimit;
    public final long sentAt;

    /** Phones that had a path of at most {@code hopLimit} hops when the message was sent. */
    public final Set<Integer> reachable = new LinkedHashSet<>();

    /** Phone index to the simulated time at which it showed the message. */
    public final Map<Integer, Long> deliveredAt = new LinkedHashMap<>();

    /** Packet IDs used for this message: the first one, plus one for every resend. */
    public final Set<String> attempts = new LinkedHashSet<>();

    public int maxHops;
    public int transfers;
    /** Time the sender got the recipient's receipt, or -1. */
    public long receiptAt = -1;

    TrackedMessage(String id, int from, int to, int hopLimit, long sentAt) {
        this.id = id;
        attempts.add(id);
        this.from = from;
        this.to = to;
        this.hopLimit = hopLimit;
        this.sentAt = sentAt;
    }

    public boolean isBroadcast() {
        return to < 0;
    }

    public boolean delivered() {
        return to >= 0 && deliveredAt.containsKey(to);
    }
}
