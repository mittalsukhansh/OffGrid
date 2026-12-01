package sim;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Compares ways of getting a message through: the app as built, resending until a receipt arrives,
 * and flooding. All methods see the same layouts and the same sender and recipient pairs.
 */
public final class Compare {
    private static final int SEEDS = 3;

    private static final class Method {
        final String name;
        final SimSettings.Relay relay;
        final boolean resend;
        final int hopLimit;

        Method(String name, SimSettings.Relay relay, boolean resend, int hopLimit) {
            this.name = name;
            this.relay = relay;
            this.resend = resend;
            this.hopLimit = hopLimit;
        }
    }

    private Compare() {}

    public static void main(String[] args) throws Exception {
        Method[] methods = {
            new Method("App as built", SimSettings.Relay.APP, false, 7),
            new Method("App + resend", SimSettings.Relay.APP, true, 7),
            new Method("Flooding", SimSettings.Relay.FLOODING, false, 7),
            new Method("Flooding + resend", SimSettings.Relay.FLOODING, true, 7),
            new Method("Flooding + resend, hop limit 15", SimSettings.Relay.FLOODING, true, 15)
        };
        String[] conditions = {
            "Normal (8 neighbours, 5% loss)",
            "Bad radio (50% loss)",
            "Crowded (16 neighbours)",
            "30% of phones switching off and on"
        };
        ExecutorService pool =
                Executors.newFixedThreadPool(
                        Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        Map<String, List<Future<LoadTest.Result>>> running = new LinkedHashMap<>();
        for (int condition = 0; condition < conditions.length; condition++)
            for (Method method : methods) {
                LoadTest.Scenario scenario =
                        new LoadTest.Scenario(method.name, conditions[condition], 200);
                if (condition == 1) scenario.loss = 0.5;
                if (condition == 2) scenario.neighbours = 16;
                if (condition == 3) scenario.churn = 0.3;
                scenario.relay = method.relay;
                scenario.resend = method.resend;
                scenario.hopLimit = method.hopLimit;
                scenario.targetHops = 7;
                scenario.privates = 40;
                List<Future<LoadTest.Result>> futures = new ArrayList<>();
                for (int seed = 1; seed <= SEEDS; seed++) {
                    long fixed = seed;
                    futures.add(pool.submit(() -> LoadTest.run(scenario, fixed)));
                }
                running.put(conditions[condition] + "|" + method.name, futures);
            }
        pool.shutdown();

        StringBuilder text = new StringBuilder("# Delivery methods compared\n\n");
        text.append(
                "Simulation results: 200 phones, "
                        + SEEDS
                        + " layouts, 40 private messages and 5 broadcasts per layout, followed for"
                        + " 10 minutes. Private recipients are within 7 hops when the message is"
                        + " sent. Only \"App as built\" describes the app; the other methods exist"
                        + " only in the simulator. Radio collisions are not modelled, which favours"
                        + " methods that send more.\n");
        long checks = 0;
        int violations = 0;
        String shown = "";
        for (Map.Entry<String, List<Future<LoadTest.Result>>> entry : running.entrySet()) {
            String[] key = entry.getKey().split("\\|");
            List<LoadTest.Result> results = new ArrayList<>();
            for (Future<LoadTest.Result> future : entry.getValue()) results.add(future.get());
            for (LoadTest.Result result : results) {
                checks += result.checks;
                violations += result.violations;
            }
            if (!key[0].equals(shown)) {
                shown = key[0];
                String heading =
                        "\n## "
                                + shown
                                + "\n\n| Method | Private delivered | Receipt back | Broadcast:"
                                + " all phones | Median delay (s) | Transfers per phone |\n"
                                + "|---|---|---|---|---|---|\n";
                text.append(heading);
                System.out.print(heading);
            }
            String row =
                    "| "
                            + key[1]
                            + " | "
                            + LoadTest.number(LoadTest.mean(results, r -> r.privateDelivered))
                            + "% | "
                            + LoadTest.number(LoadTest.mean(results, r -> r.receipts))
                            + "% | "
                            + LoadTest.number(LoadTest.mean(results, r -> r.broadcastAll))
                            + "% | "
                            + LoadTest.number(LoadTest.mean(results, r -> r.medianDelaySeconds))
                            + " | "
                            + LoadTest.number(LoadTest.mean(results, r -> r.transfersPerPhone))
                            + " |\n";
            text.append(row);
            System.out.print(row);
        }
        String footer = "\nRule checks: " + checks + ", rules broken: " + violations + ".\n";
        text.append(footer);
        System.out.print(footer);
        Path out = Paths.get("results");
        Files.createDirectories(out);
        Files.write(
                out.resolve("delivery-methods.md"),
                text.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("Written to results/delivery-methods.md");
        if (violations > 0) System.exit(1);
    }
}
