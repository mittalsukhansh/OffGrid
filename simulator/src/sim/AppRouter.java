package sim;

import com.example.offgrid.mesh.relay.RelayScheduler;
import com.example.offgrid.mesh.storage.MeshStorage;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/** The app's own forwarding logic. Every call goes straight to {@link RelayScheduler}. */
final class AppRouter implements Router {
    private final RelayScheduler scheduler;

    AppRouter(RelayScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public void start() {
        scheduler.start();
    }

    @Override
    public void pause() {
        scheduler.pause();
    }

    @Override
    public void add(MeshStorage.Pending pending) {
        scheduler.add(pending);
    }

    @Override
    public void remove(String id) {
        scheduler.remove(id);
    }

    @Override
    public boolean contains(String id) {
        return scheduler.contains(id);
    }

    @Override
    public void reconcile(Collection<String> storedIds) {
        scheduler.reconcile(storedIds);
    }

    @Override
    public void peerSeen(String address, int rssi) {
        scheduler.peerSeen(address, rssi);
    }

    @Override
    public void receivedFrom(String peer, String id) {
        scheduler.receivedFrom(peer, id);
    }

    @Override
    public void inventory(String address, String identity, Collection<String> ids) {
        scheduler.inventory(address, identity, ids);
    }

    @Override
    public List<String> inventoryIds(int cursor, int limit) {
        return scheduler.inventoryIds(cursor, limit);
    }

    @Override
    public void inventoryReady(Predicate<String> ready) {
        scheduler.inventoryReady(ready);
    }

    @Override
    public void maintenance() {
        scheduler.maintenance();
    }

    @Override
    public void schedule(long delayMs) {
        scheduler.schedule(delayMs);
    }
}
