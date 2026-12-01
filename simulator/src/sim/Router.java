package sim;

import com.example.offgrid.mesh.storage.MeshStorage;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/** What a simulated phone needs from its forwarding logic, so that the logic can be swapped. */
interface Router {
    void start();

    void pause();

    void add(MeshStorage.Pending pending);

    void remove(String id);

    boolean contains(String id);

    void reconcile(Collection<String> storedIds);

    void peerSeen(String address, int rssi);

    void receivedFrom(String peer, String id);

    void inventory(String address, String identity, Collection<String> ids);

    List<String> inventoryIds(int cursor, int limit);

    void inventoryReady(Predicate<String> ready);

    void maintenance();

    void schedule(long delayMs);
}
