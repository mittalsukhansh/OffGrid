# OffGrid mesh simulator

A desktop program that runs the OffGrid app's relay logic on many simulated phones. It needs a JDK
(tested with JDK 25 on Windows). It does not need Android Studio, the Android SDK or a phone.
[JAVA_CONCEPTS.md](JAVA_CONCEPTS.md) shows the class diagram and the Java features used.

## Run it

Double-click a file in this folder, or run it from a terminal opened here.

| File | What it does |
| --- | --- |
| `run-demo.cmd` | Opens the visual demo |
| `run-tests.cmd` | Builds and runs the simulator's 11 tests |
| `run-loadtest.cmd` | Full load test up to 2,000 phones; takes several minutes |
| `run-loadtest.cmd --quick` | Shorter run up to 250 phones |
| `run-whatif.cmd` | Finds what causes lost messages |
| `run-compare.cmd` | Compares delivery methods |
| `run-app-tests.cmd` | Runs 78 of the app's own unit tests |
| `build.cmd` | Compiles only; run it after changing code |

The load test and the experiment overwrite the files in `results/`. A `--quick` run overwrites them
with the smaller run, so add `--out out\quick` to keep the full results.

## Demo script (about two minutes)

1. Start with the **A - B - C** layout. A and C are out of range of each other.
2. **Shift-click B** to switch it off, then press **Send private**. A keeps the message (orange).
3. Shift-click B again. The message moves to B, then C, and a receipt returns to A. This can take
   a little while because the phones check their surroundings every 5 seconds. Use the speed box
   to hurry it.
4. Type a number of phones (2 to 1,000), press **New layout**, then **Broadcast** and watch it
   spread. **Add these** adds that many phones to the current layout.
5. Raise **Packet loss** or lower the **Hop limit** and send again.

Left-click chooses the sender (drag to move it). Right-click chooses the recipient.

## Delivery methods

| Setting | What it does | In the app? |
|---|---|---|
| **App relay** | The app's `RelayScheduler`: each phone forwards a packet at most 6 times | Yes |
| **Flooding** | `FloodRouter`: every packet is offered to every neighbour, repeatedly, until its lifetime ends | No |
| **Resend until receipt** | The sender sends a private message again after 1, 3, 7 minutes and then every 4, for up to an hour, until the receipt arrives. The recipient shows it once. | No |

**No method can guarantee delivery.** A message cannot arrive if the recipient is off the whole
time, no chain of phones ever connects the two, or every path is longer than the hop limit.

Changing the forwarding method rebuilds the same layout and clears messages. In the simulator's
two added methods, a receipt gets the same hop limit as its message when that is above 7.

## What is real and what is simulated

| From the app, unchanged | Simulated or rewritten here |
| --- | --- |
| `RelayScheduler`: what to forward, to whom, when | Bluetooth: range, delay, packet loss, signal strength |
| `MeshMessage`: packet format | Storage: memory instead of the encrypted database |
| `FrameCodec`: splitting packets into frames | Accepting a packet: rewritten from `MeshProtocol` |
| `FloodGuard`: rate limits | Signatures and encryption: left out |
| `InventoryExchange`, `MessageCache` | Phone positions and the clock |

The app's files are compiled directly from `../app/src/main/java`. Nothing there is edited. The two
files in `stubs/` stand in for Android annotations.

Also left out: key announcements, media, Wi-Fi, replay windows, limits on incoming connections and
anything Android does in the background. Delay values are assumptions, so delays in seconds only
compare scenarios with each other.

## Rules checked during every load test

- A phone sends on at most 3 connections at once, with at most 20 packets each.
- A phone forwards one packet at most 6 times, and at most 3 times to one neighbour (app relay
  only; flooding has no such cap).
- A queue never holds more than 200 packets.
- Nothing is sent with no hops left or after its 10 minute lifetime.
- The scheduler reports no errors.

The per-neighbour count restarts when a phone is switched off, because its neighbours forget it.

## Results

Simulated results from 90 runs (30 scenarios, 3 random layouts each) with up to 2,000 phones.

**No rule was broken** in 11,750,735 checks.

| Finding | Numbers |
|---|---|
| Large networks outgrow the hop limit | A broadcast reached 100% of phones at 10 phones, 62% at 100 and 5.3% at 2,000 |
| Some phones within 7 hops are still missed | 67.7% to 100% of them were reached across the size tests |
| Crowding lowers delivery | Broadcast within the limit: 94.5% with about 4 neighbours, 53.9% with 16, 36% with 100 |
| Packet loss slows and then reduces delivery | From 0% to 70% loss: 73.8% to 51.4% within the limit, median delay 4.6 s to 50 s |
| Heavy traffic hits the rate limits | 300 messages in a minute among 100 phones: 33.4% within the limit |

### Why messages go missing

From `results/whatif.md`, which changes one setting at a time (no packet loss, inventory off):

- **Hop limit:** raising it from 7 to 15 (200 phones, 8 neighbours) raised the share of all phones
  reached by a broadcast from 37.9% to 90.8%.
- **Forwarding cap:** with 16 neighbours, raising it from 6 to 12 raised delivery within the limit
  from 53.5% to 66.4%, with about 2.6 times the transfers. With 8 neighbours the gain was small.
- **Rate limits:** in the heavy traffic case, turning them off raised delivery within the limit from
  31.7% to 64.5%.

These are trade-offs, not recommended changes: the limits also hold down traffic and abuse.

### Delivery methods compared

Private messages delivered, with the receipt rate in brackets (200 phones, from
`results/delivery-methods.md`):

| Method | Normal | 50% loss | 16 neighbours | Transfers per phone, normal |
|---|---|---|---|---|
| App as built | 70.8% (66.7%) | 62.5% (55.0%) | 48.3% (40.8%) | 118 |
| App + resend | 84.2% (78.3%) | 72.5% (59.2%) | 54.2% (50.0%) | 190 |
| Flooding | 80.0% (75.8%) | 63.3% (50.8%) | 73.3% (68.3%) | 304 |
| Flooding + resend | 95.8% (92.5%) | 77.5% (64.2%) | 89.2% (84.2%) | 457 |
| Flooding + resend, hop limit 15 | 100% (100%) | 95.0% (90.8%) | 100% (100%) | 1,363 |

More delivery costs more traffic: the last row used about 12 times the transfers of the app.
Radio collisions are not modelled, so the high-traffic methods look better here than they would
on real radios. The 100% results apply to these layouts and recipients within 7 hops; they are
not a guarantee.

### Reading the numbers

- Each scenario has only 15 broadcasts and 60 private messages across its 3 layouts, so differences
  of several points can be chance. For example, 10% loss scored higher than 0% for private messages.
- "Within hop limit" is measured against the phones reachable when the message was sent. With
  phones switching off that set changes, so those rows score higher and cannot be compared with
  the others.
- Receipts always use a hop limit of 7. In the hop limit tests at 11 and 15, messages arrived but
  receipts came back far less often (31.7% and 23.3%).

Files:

- `results/summary.md`: tables for every scenario
- `results/loadtest.csv`: every individual run
- `results/whatif.md`: causes of lost messages
- `results/delivery-methods.md`: delivery methods compared
- `results/*.png`: graphs

These are simulation results. They do not show how real phones or radios behave.

## Libraries

Downloaded from Maven Central into `lib/`: `json-20250517.jar` (org.json),
`junit-4.13.2.jar` and `hamcrest-core-1.3.jar`.
