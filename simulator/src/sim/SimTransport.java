package sim;

import com.example.offgrid.MeshMessage;
import com.example.offgrid.mesh.storage.MeshStorage;
import com.example.offgrid.mesh.transport.FrameCodec;
import com.example.offgrid.mesh.transport.MeshTransport;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Simulated Bluetooth. It calls the scheduler back in the same order as the app's
 * GattOutboundSession and splits packets with the app's FrameCodec.
 */
final class SimTransport implements MeshTransport {
    private final SimNetwork network;
    private final SimNode owner;
    private final Set<Session> sessions = new LinkedHashSet<>();
    private int relaySessions;

    SimTransport(SimNetwork network, SimNode owner) {
        this.network = network;
        this.owner = owner;
    }

    @Override
    public void start(Listener listener) {}

    @Override
    public void stop() {
        cancelSends();
    }

    @Override
    public void maintain() {}

    @Override
    public void send(String peer, List<Packet> packets, SendListener listener) {
        new Session(peer, packets, listener, true).start();
    }

    /** Inventory handshakes bypass the relay scheduler, so its limits do not apply to them. */
    void sendInventory(String peer, Packet packet) {
        List<Packet> single = new ArrayList<>();
        single.add(packet);
        new Session(
                        peer,
                        single,
                        new SendListener() {
                            @Override
                            public boolean shouldSend(String id) {
                                return owner.online();
                            }

                            @Override
                            public void onForwarded(String id) {}

                            @Override
                            public void onComplete(String failure, boolean incompatible) {}
                        },
                        false)
                .start();
    }

    @Override
    public void cancelSends() {
        for (Session session : new ArrayList<>(sessions)) session.finish("cancelled");
    }

    private final class Session {
        final String peer;
        final List<Packet> packets;
        final SendListener listener;
        final boolean relayed;
        int index;
        boolean finished;
        List<byte[]> frames;
        SimNetwork.InAir inAir;

        Session(String peer, List<Packet> packets, SendListener listener, boolean relayed) {
            this.peer = peer;
            this.packets = packets;
            this.listener = listener;
            this.relayed = relayed;
        }

        void start() {
            sessions.add(this);
            if (relayed) {
                relaySessions++;
                network.invariants.session(relaySessions, packets.size());
            }
            listener.onAttempt(packets.get(0).id, this::abort);
            if (finished) return;
            long jitter = network.random.nextInt((int) network.settings.connectMs / 2 + 1);
            network.clock.after(network.settings.connectMs + jitter, this::next);
        }

        void abort() {
            finish("cancelled");
        }

        private void next() {
            if (finished) return;
            if (!network.linked(owner, peer)) {
                finish("unreachable");
                return;
            }
            while (index < packets.size() && !listener.shouldSend(packets.get(index).id)) index++;
            if (index >= packets.size()) {
                finish(null);
                return;
            }
            listener.onAttempt(packets.get(index).id, this::abort);
            if (finished) return;
            frames = FrameCodec.fragment(packets.get(index).bytes, network.settings.mtu);
            long airtime = frames.size() * network.settings.frameMs;
            if (relayed) inAir = network.startTransfer(owner, peer, packets.get(index).id, airtime);
            network.clock.after(airtime, this::deliver);
        }

        private void deliver() {
            if (finished) return;
            network.endTransfer(inAir);
            if (!network.linked(owner, peer)
                    || network.random.nextDouble() < network.settings.loss) {
                finish("write failed");
                return;
            }
            SimNode receiver = network.node(peer);
            byte[] complete = null;
            for (byte[] frame : frames) {
                if (network.settings.floodGuard && !receiver.flood.allowFrame(owner.address)) {
                    network.floodDrops++;
                    finish("write rejected");
                    return;
                }
                complete = receiver.codec.accept(owner.address, frame, network.clock.now());
            }
            if (complete == null) throw new IllegalStateException("Frames did not reassemble");
            Packet packet = packets.get(index);
            if (relayed) {
                // Using the queued copy avoids decoding the same bytes twice.
                MeshStorage.Pending queued = owner.storage.pending(packet.id);
                network.transferred(
                        owner,
                        peer,
                        queued != null ? queued.message : MeshMessage.fromBytes(packet.bytes));
            } else network.inventoryTransfers++;
            receiver.receive(owner.address, complete);
            listener.onForwarded(packet.id);
            index++;
            next();
        }

        void finish(String failure) {
            if (finished) return;
            finished = true;
            sessions.remove(this);
            network.endTransfer(inAir);
            if (relayed) {
                relaySessions--;
                if (failure != null) network.failedSessions++;
            }
            listener.onComplete(failure, false);
        }
    }
}
