package sim;

/**
 * Assumptions of the simulated radio. None of these are measurements of real Bluetooth.
 */
public final class SimSettings {
    /** How phones decide what to forward. */
    public enum Relay {
        /** The app's own RelayScheduler. */
        APP,
        /** The simulator's FloodRouter, which offers every packet to every neighbour. */
        FLOODING
    }

    public Relay relay = Relay.APP;

    /** The sender sends a private message again, as a new packet, until its receipt arrives. */
    public boolean resend = false;

    /** First resend after this long; the gap then doubles up to {@link #resendMaxGapMs}. */
    public long resendFirstMs = 60_000;

    public long resendMaxGapMs = 240_000;

    /** No more resends once a message is this old. */
    public long resendGiveUpMs = 60 * 60_000L;

    /** Two phones are neighbours when their distance is at most this. */
    public double range = 170;

    /** Chance that sending one packet to a neighbour fails and ends the connection. */
    public double loss = 0.0;

    /** Time to open a connection. A random extra of up to half of this is added. */
    public long connectMs = 400;

    /** Time to send one Bluetooth-sized frame. */
    public long frameMs = 15;

    /** Frame size negotiation value passed to the app's FrameCodec. */
    public int mtu = 247;

    /** How often a phone notices its neighbours and runs maintenance. */
    public long beaconMs = 5_000;

    /** Use the app's FloodGuard rate limits on received frames and packets. */
    public boolean floodGuard = true;

    /** Use the app's InventoryExchange so neighbours can say which packets they already hold. */
    public boolean inventory = true;
}
