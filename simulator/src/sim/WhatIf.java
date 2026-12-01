package sim;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Asks why messages go missing by changing one limit at a time.
 *
 * <p>The forwarding cap is a constant inside the app, so this program copies RelayScheduler.java
 * into the output folder, changes the number there, and compiles that copy. The app's own file is
 * only read.
 */
public final class WhatIf {
    private static final int SEEDS = 3;
    private static final Path APP = Paths.get("..", "app", "src", "main", "java");
    private static final Path SCHEDULER =
            Paths.get("com", "example", "offgrid", "mesh", "relay", "RelayScheduler.java");
    private static final Path JSON = Paths.get("lib", "json-20250517.jar");

    private static final class Case {
        final String question;
        final int cap, phones, neighbours, hopLimit, broadcasts, privates;
        final boolean floodGuard;

        Case(String question, int cap, int phones, int neighbours, int hopLimit,
                int broadcasts, int privates, boolean floodGuard) {
            this.question = question;
            this.cap = cap;
            this.phones = phones;
            this.neighbours = neighbours;
            this.hopLimit = hopLimit;
            this.broadcasts = broadcasts;
            this.privates = privates;
            this.floodGuard = floodGuard;
        }
    }

    private WhatIf() {}

    public static void main(String[] args) throws Exception {
        List<Case> cases = new ArrayList<>();
        for (int neighbours : new int[] {8, 16})
            for (int cap : new int[] {6, 12, 24})
                cases.add(new Case("Forwarding cap", cap, 200, neighbours, 7, 5, 20, true));
        for (int cap : new int[] {6, 24})
            cases.add(new Case("Hop limit", cap, 200, 8, 15, 5, 20, true));
        cases.add(new Case("Heavy traffic", 6, 100, 8, 7, 100, 200, true));
        cases.add(new Case("Heavy traffic", 6, 100, 8, 7, 100, 200, false));
        cases.add(new Case("Heavy traffic", 24, 100, 8, 7, 100, 200, false));

        Path work = Paths.get("out", "whatif");
        List<URLClassLoader> builds = new ArrayList<>();
        ExecutorService pool =
                Executors.newFixedThreadPool(
                        Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        List<Future<double[]>> running = new ArrayList<>();
        java.util.Map<Integer, URLClassLoader> byCap = new java.util.HashMap<>();
        for (Case c : cases) {
            URLClassLoader loader = byCap.get(c.cap);
            if (loader == null) {
                loader = build(work.resolve("cap" + c.cap), c.cap);
                byCap.put(c.cap, loader);
                builds.add(loader);
            }
            java.lang.reflect.Method probe =
                    loader.loadClass("sim.LoadTest")
                            .getMethod(
                                    "probe", int.class, int.class, int.class, int.class,
                                    int.class, boolean.class, int.class);
            running.add(
                    pool.submit(
                            () ->
                                    (double[])
                                            probe.invoke(
                                                    null, c.phones, c.neighbours, c.hopLimit,
                                                    c.broadcasts, c.privates, c.floodGuard,
                                                    SEEDS)));
        }
        pool.shutdown();

        StringBuilder text = new StringBuilder("# What limits delivery?\n\n");
        text.append(
                "Simulation results with no packet loss and the inventory handshake off, averaged"
                        + " over "
                        + SEEDS
                        + " layouts. The app uses a forwarding cap of 6, a hop limit of 7 and rate"
                        + " limits on. Rows with other values run a modified copy and do not"
                        + " describe the app. Delivery receipts keep a hop limit of 7 in every row.\n\n");
        text.append(
                "| Question | Phones | Neighbours | Forward cap | Hop limit | Messages | Rate"
                        + " limits | Broadcast: within hop limit | Broadcast: all phones | Private"
                        + " delivered | Transfers per phone |\n");
        text.append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (int i = 0; i < cases.size(); i++) {
            Case c = cases.get(i);
            double[] r = running.get(i).get();
            String row =
                    String.format(
                            Locale.ROOT,
                            "| %s | %d | %d | %d | %d | %d | %s | %.1f%% | %.1f%% | %.1f%% |"
                                    + " %.1f |%n",
                            c.question, c.phones, c.neighbours, c.cap, c.hopLimit,
                            c.broadcasts + c.privates, c.floodGuard ? "on" : "off",
                            r[0], r[1], r[2], r[3]);
            text.append(row);
            System.out.print(row);
        }
        for (URLClassLoader loader : builds) loader.close();
        Files.createDirectories(Paths.get("results"));
        Files.write(
                Paths.get("results", "whatif.md"),
                text.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("Written to results/whatif.md");
    }

    /** Compiles the simulator against a copy of the scheduler that has a different cap. */
    private static URLClassLoader build(Path folder, int cap) throws IOException {
        Path copy = folder.resolve("source").resolve(SCHEDULER);
        Files.createDirectories(copy.getParent());
        String source =
                new String(Files.readAllBytes(APP.resolve(SCHEDULER)), StandardCharsets.UTF_8);
        String expected = "int MAX_FORWARDS = 6;";
        if (!source.contains(expected))
            throw new IllegalStateException("The app's forwarding cap is no longer 6");
        Files.write(
                copy,
                source.replace(expected, "int MAX_FORWARDS = " + cap + ";")
                        .getBytes(StandardCharsets.UTF_8));
        Path classes = folder.resolve("classes");
        Files.createDirectories(classes);
        List<String> options = new ArrayList<>();
        java.util.Collections.addAll(
                options,
                "-nowarn", "-encoding", "UTF-8", "-cp", JSON.toString(),
                "-sourcepath",
                folder.resolve("source") + java.io.File.pathSeparator + APP,
                "-d", classes.toString(), copy.toString());
        for (Path root : new Path[] {Paths.get("src"), Paths.get("stubs")})
            try (Stream<Path> files = Files.walk(root)) {
                files.filter(f -> f.toString().endsWith(".java"))
                        .forEach(f -> options.add(f.toString()));
            }
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("Run this with a JDK, not a JRE");
        if (compiler.run(null, null, null, options.toArray(new String[0])) != 0)
            throw new IllegalStateException("Could not compile the copy with cap " + cap);
        return new URLClassLoader(
                new URL[] {classes.toUri().toURL(), JSON.toUri().toURL()},
                ClassLoader.getPlatformClassLoader());
    }
}
