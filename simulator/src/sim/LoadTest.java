package sim;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Runs many simulated phones without a window and writes the results to CSV, Markdown and charts.
 */
public final class LoadTest {
    /** Messages are sent during the first minute, then followed for their 10 minute lifetime. */
    private static final long SEND_WINDOW_MS = 60_000;

    private static final long WARMUP_MS = 20_000;
    private static final long RUN_MS = 10 * 60_000;
    private static final long CHURN_PERIOD_MS = 30_000;

    public static final class Scenario {
        final String name;
        final String group;
        final int phones;
        /** Average number of neighbours; the area grows with the phone count to keep this. */
        double neighbours = 8;

        double loss = 0.05;
        int hopLimit = 7;
        /** Share of phones switched off, re-chosen every 30 seconds. */
        double churn = 0;

        int broadcasts = 5;
        int privates = 20;
        boolean floodGuard = true;
        boolean inventory = true;
        SimSettings.Relay relay = SimSettings.Relay.APP;
        boolean resend = false;
        /** Private recipients are picked within this many hops; 0 means the hop limit. */
        int targetHops = 0;

        Scenario(String name, String group, int phones) {
            this.name = name;
            this.group = group;
            this.phones = phones;
        }
    }

    public static final class Result {
        /** Percentage of phones within the hop limit that received a broadcast. */
        double broadcastReachable;
        /** Percentage of all other phones that received a broadcast. */
        double broadcastAll;
        /** Percentage of private messages delivered; recipients start within the hop limit. */
        double privateDelivered;

        double receipts;
        double medianDelaySeconds;
        int maxHops;
        long transfers;
        double transfersPerPhone;
        long floodDrops;
        long failedSessions;
        long checks;
        int violations;
        Map<String, Integer> violationDetail = new LinkedHashMap<>();
        double realSeconds;
    }

    static Result run(Scenario scenario, long seed) {
        long started = System.nanoTime();
        SimSettings settings = new SimSettings();
        settings.loss = scenario.loss;
        settings.floodGuard = scenario.floodGuard;
        settings.inventory = scenario.inventory;
        settings.relay = scenario.relay;
        settings.resend = scenario.resend;
        SimNetwork network = new SimNetwork(settings, seed);
        Random random = new Random(seed * 31 + 7);
        double side =
                Math.sqrt(
                        scenario.phones
                                * Math.PI
                                * settings.range
                                * settings.range
                                / scenario.neighbours);
        for (int i = 0; i < scenario.phones; i++)
            network.addNode(random.nextDouble() * side, random.nextDouble() * side);
        network.run(WARMUP_MS);

        List<TrackedMessage> broadcasts = new ArrayList<>();
        List<TrackedMessage> privates = new ArrayList<>();
        int total = scenario.broadcasts + scenario.privates;
        for (int i = 0; i < total; i++) {
            boolean broadcast = i < scenario.broadcasts;
            long at = random.nextInt((int) SEND_WINDOW_MS);
            network.later(
                    at,
                    () -> {
                        // A switched-off phone cannot send, and an isolated one has no recipient.
                        for (int attempt = 0; attempt < 100; attempt++) {
                            SimNode from =
                                    network.nodes().get(random.nextInt(scenario.phones));
                            if (!from.online()) continue;
                            if (broadcast) {
                                broadcasts.add(network.broadcast(from, scenario.hopLimit));
                                return;
                            }
                            int[] hops = network.hopsFrom(from);
                            int limit =
                                    scenario.targetHops > 0
                                            ? scenario.targetHops
                                            : scenario.hopLimit;
                            List<SimNode> near = new ArrayList<>();
                            for (int n = 0; n < hops.length; n++)
                                if (hops[n] > 0 && hops[n] <= limit)
                                    near.add(network.nodes().get(n));
                            if (near.isEmpty()) continue;
                            privates.add(
                                    network.sendPrivate(
                                            from,
                                            near.get(random.nextInt(near.size())),
                                            scenario.hopLimit));
                            return;
                        }
                    });
        }
        if (scenario.churn > 0)
            for (long at = 0; at < RUN_MS; at += CHURN_PERIOD_MS)
                network.later(
                        at,
                        () -> {
                            List<SimNode> shuffled = new ArrayList<>(network.nodes());
                            Collections.shuffle(shuffled, random);
                            int off = (int) Math.round(scenario.churn * shuffled.size());
                            for (int n = 0; n < shuffled.size(); n++)
                                network.setOnline(shuffled.get(n), n >= off);
                        });
        network.run(RUN_MS);

        Result result = new Result();
        double reached = 0, reachable = 0, everyone = 0;
        List<Long> delays = new ArrayList<>();
        for (TrackedMessage message : broadcasts) {
            for (Map.Entry<Integer, Long> delivery : message.deliveredAt.entrySet()) {
                if (message.reachable.contains(delivery.getKey())) reached++;
                delays.add(delivery.getValue() - message.sentAt);
            }
            reachable += message.reachable.size();
            everyone += message.deliveredAt.size();
            result.maxHops = Math.max(result.maxHops, message.maxHops);
        }
        result.broadcastReachable = percent(reached, reachable);
        result.broadcastAll =
                percent(everyone, (double) broadcasts.size() * (scenario.phones - 1));
        int delivered = 0, confirmed = 0;
        for (TrackedMessage message : privates) {
            if (message.delivered()) {
                delivered++;
                delays.add(message.deliveredAt.get(message.to) - message.sentAt);
            }
            if (message.receiptAt >= 0) confirmed++;
            result.maxHops = Math.max(result.maxHops, message.maxHops);
        }
        result.privateDelivered = percent(delivered, privates.size());
        result.receipts = percent(confirmed, privates.size());
        Collections.sort(delays);
        result.medianDelaySeconds =
                delays.isEmpty() ? Double.NaN : delays.get(delays.size() / 2) / 1000.0;
        result.transfers = network.packetTransfers;
        result.transfersPerPhone = (double) network.packetTransfers / scenario.phones;
        result.floodDrops = network.floodDrops;
        result.failedSessions = network.failedSessions;
        result.checks = network.invariants.checks();
        result.violations = network.invariants.totalViolations();
        result.violationDetail.putAll(network.invariants.violations());
        result.realSeconds = (System.nanoTime() - started) / 1e9;
        return result;
    }

    private static double percent(double part, double whole) {
        return whole == 0 ? Double.NaN : 100.0 * part / whole;
    }

    /**
     * One no-loss, no-inventory case for {@link WhatIf}. Returns broadcast within the hop limit,
     * broadcast to all phones, private delivery (percentages) and transfers per phone.
     */
    public static double[] probe(
            int phones,
            int neighbours,
            int hopLimit,
            int broadcasts,
            int privates,
            boolean floodGuard,
            int seeds) {
        Scenario scenario = new Scenario("what-if", "what-if", phones);
        scenario.neighbours = neighbours;
        scenario.loss = 0;
        scenario.inventory = false;
        scenario.hopLimit = hopLimit;
        scenario.broadcasts = broadcasts;
        scenario.privates = privates;
        scenario.floodGuard = floodGuard;
        List<Result> results = new ArrayList<>();
        for (int seed = 1; seed <= seeds; seed++) results.add(run(scenario, seed));
        return new double[] {
            mean(results, r -> r.broadcastReachable),
            mean(results, r -> r.broadcastAll),
            mean(results, r -> r.privateDelivered),
            mean(results, r -> r.transfersPerPhone)
        };
    }

    static List<Scenario> scenarios(int maxPhones) {
        List<Scenario> list = new ArrayList<>();
        for (int phones : new int[] {10, 50, 100, 250, 500, 1000, 2000})
            if (phones <= maxPhones)
                list.add(new Scenario(phones + " phones", "Network size", phones));
        for (int loss : new int[] {0, 10, 30, 50, 70}) {
            Scenario s = new Scenario(loss + "% loss", "Packet loss", 200);
            s.loss = loss / 100.0;
            list.add(s);
        }
        for (int hops : new int[] {1, 3, 7, 11, 15}) {
            Scenario s = new Scenario("Hop limit " + hops, "Hop limit", Math.min(500, maxPhones));
            s.hopLimit = hops;
            list.add(s);
        }
        for (int churn : new int[] {10, 30, 50}) {
            Scenario s = new Scenario(churn + "% switched off", "Phones going off and on", 200);
            s.churn = churn / 100.0;
            list.add(s);
        }
        Scenario busy = new Scenario("300 messages in a minute", "Stress", 100);
        busy.broadcasts = 100;
        busy.privates = 200;
        list.add(busy);
        for (int near : new int[] {4, 6, 8, 16}) {
            Scenario s = causes("About " + near + " neighbours");
            s.neighbours = near;
            list.add(s);
        }
        Scenario noLimits = causes("8 neighbours, rate limits off");
        noLimits.floodGuard = false;
        list.add(noLimits);
        Scenario noInventory = causes("8 neighbours, inventory off");
        noInventory.inventory = false;
        list.add(noInventory);
        String[] variants = {"", ", rate limits off", ", inventory off"};
        for (int variant = 0; variant < variants.length; variant++) {
            Scenario dense =
                    new Scenario(
                            "About 100 neighbours" + variants[variant], "Crowded area", 300);
            dense.neighbours = 100;
            dense.floodGuard = variant != 1;
            dense.inventory = variant != 2;
            list.add(dense);
        }
        return list;
    }

    private static Scenario causes(String name) {
        Scenario scenario = new Scenario(name, "What limits delivery (no packet loss)", 200);
        scenario.loss = 0;
        return scenario;
    }

    static double mean(List<Result> results, java.util.function.ToDoubleFunction<Result> f) {
        double sum = 0;
        int count = 0;
        for (Result result : results) {
            double value = f.applyAsDouble(result);
            if (Double.isNaN(value)) continue;
            sum += value;
            count++;
        }
        return count == 0 ? Double.NaN : sum / count;
    }

    static String number(double value) {
        return Double.isNaN(value) ? "-" : String.format(Locale.ROOT, "%.1f", value);
    }

    public static void main(String[] args) throws IOException {
        int seeds = 3;
        int maxPhones = 2000;
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        Path out = Paths.get("results");
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--quick":
                    seeds = 1;
                    maxPhones = 250;
                    break;
                case "--seeds":
                    seeds = Integer.parseInt(args[++i]);
                    break;
                case "--max":
                    maxPhones = Integer.parseInt(args[++i]);
                    break;
                case "--threads":
                    threads = Integer.parseInt(args[++i]);
                    break;
                case "--out":
                    out = Paths.get(args[++i]);
                    break;
                default:
                    System.err.println("Options: --quick, --seeds N, --max PHONES, --threads N, --out FOLDER");
                    System.exit(2);
            }
        }
        Files.createDirectories(out);
        StringBuilder csv =
                new StringBuilder(
                        "group,scenario,seed,phones,neighbours,loss,hop_limit,churn,broadcasts,"
                                + "privates,broadcast_within_limit_pct,broadcast_all_pct,"
                                + "private_delivered_pct,receipts_pct,median_delay_s,max_hops,"
                                + "transfers,flood_drops,failed_sessions,checks,violations,"
                                + "real_s\n");
        Map<Scenario, List<Result>> all = new LinkedHashMap<>();
        Map<String, Integer> violations = new LinkedHashMap<>();
        long checks = 0;
        // Every run has its own network, so runs can safely share the processor's cores.
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        Map<Scenario, List<Future<Result>>> running = new LinkedHashMap<>();
        for (Scenario scenario : scenarios(maxPhones)) {
            List<Future<Result>> futures = new ArrayList<>();
            for (int seed = 1; seed <= seeds; seed++) {
                long fixed = seed;
                futures.add(pool.submit(() -> run(scenario, fixed)));
            }
            running.put(scenario, futures);
        }
        pool.shutdown();
        for (Map.Entry<Scenario, List<Future<Result>>> waiting : running.entrySet()) {
            Scenario scenario = waiting.getKey();
            List<Result> results = new ArrayList<>();
            for (int seed = 1; seed <= seeds; seed++) {
                Result r;
                try {
                    r = waiting.getValue().get(seed - 1).get();
                } catch (InterruptedException | ExecutionException e) {
                    pool.shutdownNow();
                    throw new IllegalStateException(
                            "Run failed: " + scenario.name + ", seed " + seed, e);
                }
                results.add(r);
                checks += r.checks;
                for (Map.Entry<String, Integer> entry : r.violationDetail.entrySet())
                    violations.merge(entry.getKey(), entry.getValue(), Integer::sum);
                csv.append(
                        String.format(
                                Locale.ROOT,
                                "%s,%s,%d,%d,%.0f,%.2f,%d,%.2f,%d,%d,%s,%s,%s,%s,%s,%d,%d,%d,%d,"
                                        + "%d,%d,%.2f%n",
                                scenario.group,
                                scenario.name,
                                seed,
                                scenario.phones,
                                scenario.neighbours,
                                scenario.loss,
                                scenario.hopLimit,
                                scenario.churn,
                                scenario.broadcasts,
                                scenario.privates,
                                number(r.broadcastReachable),
                                number(r.broadcastAll),
                                number(r.privateDelivered),
                                number(r.receipts),
                                number(r.medianDelaySeconds),
                                r.maxHops,
                                r.transfers,
                                r.floodDrops,
                                r.failedSessions,
                                r.checks,
                                r.violations,
                                r.realSeconds));
                System.out.printf(
                        Locale.ROOT,
                        "%-24s %-26s seed %d  broadcast %6s%%  private %6s%%  violations %d  %.1fs%n",
                        scenario.group,
                        scenario.name,
                        seed,
                        number(r.broadcastReachable),
                        number(r.privateDelivered),
                        r.violations,
                        r.realSeconds);
            }
            all.put(scenario, results);
        }
        write(out.resolve("loadtest.csv"), csv.toString());
        write(out.resolve("summary.md"), summary(all, violations, checks, seeds));
        Charts.write(out, all);
        int total = 0;
        for (int count : violations.values()) total += count;
        System.out.println();
        System.out.println("Rule checks: " + checks + ", violations: " + total);
        violations.forEach((rule, count) -> System.out.println("  " + count + "  " + rule));
        System.out.println("Results written to " + out.toAbsolutePath());
        if (total > 0) System.exit(1);
    }

    private static void write(Path path, String text) throws IOException {
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private static String summary(
            Map<Scenario, List<Result>> all,
            Map<String, Integer> violations,
            long checks,
            int seeds) {
        StringBuilder text = new StringBuilder("# Load test results\n\n");
        text.append(
                "Simulation results, not measurements of real phones or radios. Each row is the"
                        + " average of "
                        + seeds
                        + " random layout(s). Unless the row says otherwise: about 8 neighbours per"
                        + " phone, 5% packet loss, hop limit 7, 5 broadcasts and 20 private"
                        + " messages. A percentage within the hop limit only counts phones"
                        + " that had a short enough path when the message was sent, so rows with"
                        + " different hop limits, or with phones switching off, are measured"
                        + " against different sets of phones. Delivery receipts always use the app's"
                        + " fixed hop limit of 7, including in rows where messages use another"
                        + " value.\n");
        String group = "";
        for (Map.Entry<Scenario, List<Result>> entry : all.entrySet()) {
            Scenario s = entry.getKey();
            List<Result> r = entry.getValue();
            if (!s.group.equals(group)) {
                group = s.group;
                text.append("\n## ").append(group).append("\n\n");
                text.append(
                        "| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones |"
                                + " Private delivered | Receipt back | Median delay (s) |"
                                + " Transfers per phone | Rate-limit drops | Violations |\n");
                text.append("|---|---|---|---|---|---|---|---|---|---|\n");
            }
            int broken = 0;
            for (Result each : r) broken += each.violations;
            text.append("| ")
                    .append(s.name)
                    .append(" | ")
                    .append(s.phones)
                    .append(" | ")
                    .append(number(mean(r, x -> x.broadcastReachable)))
                    .append("% | ")
                    .append(number(mean(r, x -> x.broadcastAll)))
                    .append("% | ")
                    .append(number(mean(r, x -> x.privateDelivered)))
                    .append("% | ")
                    .append(number(mean(r, x -> x.receipts)))
                    .append("% | ")
                    .append(number(mean(r, x -> x.medianDelaySeconds)))
                    .append(" | ")
                    .append(number(mean(r, x -> x.transfersPerPhone)))
                    .append(" | ")
                    .append(Math.round(mean(r, x -> x.floodDrops)))
                    .append(" | ")
                    .append(broken)
                    .append(" |\n");
        }
        text.append("\n## Rules checked\n\n")
                .append(checks)
                .append(" individual checks across all runs.\n\n| Rule broken | Times |\n|---|---|\n");
        violations.forEach(
                (rule, count) ->
                        text.append("| ").append(rule).append(" | ").append(count).append(" |\n"));
        return text.toString();
    }

    static Map<Scenario, Double> series(
            Map<Scenario, List<Result>> all,
            String group,
            java.util.function.ToDoubleFunction<Result> value) {
        Map<Scenario, Double> points = new LinkedHashMap<>();
        for (Map.Entry<Scenario, List<Result>> entry : all.entrySet())
            if (entry.getKey().group.equals(group))
                points.put(entry.getKey(), mean(entry.getValue(), value));
        return points;
    }
}
