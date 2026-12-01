# Java concepts in the simulator

Where each idea appears. Files are in `src/sim/` unless a path is given.

## How the classes fit

`MeshStorage`, `MeshTransport`, `RelayScheduler.Timer` and `RelayScheduler` come from the app.
Everything else here belongs to the simulator.

```mermaid
classDiagram
    class MeshStorage { <<interface>> }
    class MeshTransport { <<interface>> }
    class Timer { <<interface>> }
    class Router { <<interface>> }

    MeshStorage <|.. SimStorage
    MeshTransport <|.. SimTransport
    Timer <|.. SimNode
    Router <|.. AppRouter
    Router <|.. FloodRouter
    AppRouter --> RelayScheduler : passes calls to

    SimulatorApp --> SimNetwork
    SimNetwork *-- "many" SimNode
    SimNetwork *-- VirtualClock
    SimNetwork *-- Invariants
    SimNetwork --> "many" TrackedMessage
    SimNode --> Router
    SimNode *-- SimStorage
    SimNode *-- SimTransport
```

## Object-oriented design

| Concept | Where | Why it is used |
| --- | --- | --- |
| Interface implementation | `SimStorage implements MeshStorage`, `SimTransport implements MeshTransport` | The app's relay code runs on a computer because fakes replace the database and Bluetooth |
| Several interfaces on one class | `SimNode` implements `RelayScheduler.Timer`, `RelayScheduler.Listener` and `InventoryExchange.Link` | One simulated phone plays each role the app code asks for |
| Strategy pattern | `Router`, with `AppRouter` and `FloodRouter`; chosen in the `SimNode` constructor | Forwarding logic can be swapped without changing the rest |
| Adapter | `AppRouter` | Makes the app's `RelayScheduler` fit the `Router` interface without editing it |
| Encapsulation | `SimNetwork.nodes()` and `messages()` return unmodifiable views | Callers can read the lists but cannot change them |
| Enum | `SimSettings.Relay` | A fixed set of forwarding choices |
| Static nested class | `VirtualClock.Event`, `SimNetwork.InAir`, `LoadTest.Scenario` | Small types that belong to one class |
| Anonymous class | `FloodRouter.listener`, the mouse handler in `ui/NetworkPanel` | A one-off implementation where it is used |
| Callback interface | `NetworkPanel.Actions`, implemented by `SimulatorApp` | The drawing panel reports clicks without depending on the window |

## Collections and algorithms

| Concept | Where | Why it is used |
| --- | --- | --- |
| `PriorityQueue` with `Comparable` | `VirtualClock` | The earliest event always runs next |
| Event-driven simulation | `VirtualClock.runUntil` | Time jumps between events, so simulated minutes do not take real minutes |
| Breadth-first search with `ArrayDeque` | `SimNetwork.hopsFrom` | Finds the fewest hops from one phone to every other |
| Spatial grid in a `HashMap` | `SimNetwork.neighbours` | Looks only at nearby cells instead of at every phone |
| `LinkedHashMap` and `LinkedHashSet` | `FloodRouter` | Keeps insertion order, so the oldest entry is dropped first |
| `IdentityHashMap` | `SimNode` | Looks timers and encoded packets up by object, not by `equals` |
| `Comparator` chaining | `FloodRouter.batchFor` | Sends receipts first, then the least offered packets |
| Exponential backoff | `SimNetwork.resendLater`, `FloodRouter` | Waits longer after each repeat |
| Seeded `Random` | `SimNetwork` | The same seed gives the same run |

## Language and library features

| Concept | Where | Why it is used |
| --- | --- | --- |
| Lambdas and method references | `FloodRouter`, `SimNode`, `ui/SimulatorApp` | Short callbacks and event handlers |
| Functional interfaces (`Consumer`, `Function`, `Predicate`) | `SimNetwork.onLog`, the packet encoder, `Router.inventoryReady` | Passes behaviour as a value |
| Generics | `Map<Scenario, List<Future<Result>>>` in `LoadTest` | Type-checked containers |
| Thread pool (`ExecutorService`, `Future`) | `LoadTest`, `WhatIf`, `Compare` | Runs independent simulations on several cores; they share no changing state |
| Exceptions | `SimNetwork.sendPrivate`, `LoadTest` | Rejects bad input and reports which run failed |
| Try-with-resources | `WhatIf` | Closes the file stream automatically |
| File and image output | `LoadTest`, `Charts` | Writes tables, a CSV file and graphs |
| Swing and 2D drawing | `ui/SimulatorApp`, `ui/NetworkPanel` | The window, its controls and the phone map |
| JUnit 4 | `test/sim/SimulatorTest.java` | 11 tests of delivery, expiry, hop limits, loss and repeatability |
