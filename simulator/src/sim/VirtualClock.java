package sim;

import java.util.PriorityQueue;

/**
 * Simulated time. Events run in time order on one thread, so ten simulated minutes take only as
 * long as the work inside them.
 */
public final class VirtualClock {
    public static final class Event implements Comparable<Event> {
        private final long at;
        private final long order;
        private final Runnable task;
        private boolean cancelled;

        private Event(long at, long order, Runnable task) {
            this.at = at;
            this.order = order;
            this.task = task;
        }

        public void cancel() {
            cancelled = true;
        }

        @Override
        public int compareTo(Event other) {
            return at != other.at ? Long.compare(at, other.at) : Long.compare(order, other.order);
        }
    }

    private final PriorityQueue<Event> queue = new PriorityQueue<>();
    private long now;
    private long order;

    public long now() {
        return now;
    }

    public Event after(long delayMs, Runnable task) {
        Event event = new Event(now + Math.max(0, delayMs), order++, task);
        queue.add(event);
        return event;
    }

    /** Runs every event due up to {@code time}, then moves the clock there. */
    public void runUntil(long time) {
        while (!queue.isEmpty() && queue.peek().at <= time) {
            Event event = queue.poll();
            if (event.cancelled) continue;
            now = event.at;
            event.task.run();
        }
        now = Math.max(now, time);
    }
}
