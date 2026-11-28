package spire;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Entry point: generates a map, solves every objective, and writes the results. */
public final class Main {
    private static final int BONUS_SEARCH_LIMIT = 200_000;
    private static final long BONUS_SEARCH_MILLIS = 10_000;

    private static final String USAGE = String.join("\n",
            "Usage: java -cp out spire.Main [options]",
            "  --seed N                 rebuild a particular map",
            "  --rows N                 number of floors (default 12)",
            "  --cols N                 number of columns (default 8)",
            "  --span N                 maximum column distance of an edge (default 2)",
            "  --ends MIN-MAX           node count of the first and last rows (default 3-5)",
            "  --prob E,Y,T,R,M         weights for Enemy,Mystery,Treasure,Rest,Merchant",
            "  --no-repeat A,B,...      types that cannot follow themselves (or 'none')",
            "  --objective max:TYPE     extra route (also min:TYPE); may be repeated",
            "  --weight FROM:TO=N       change one bonus edge weight (one direction)",
            "  --long-penalty N         extra weight for a 2-column edge (default 1)",
            "  --budget N               bonus route cost (default 18)",
            "  --exact-cost             use a map whose cheapest route equals the budget",
            "  --no-bench               skip the timing tests",
            "  --quiet                  do not print the adjacency matrix and list",
            "  --out DIR                output folder (default 'output')",
            "  --help                   show this message");

    /** Settings that come from the command line. */
    private static final class Options {
        final Config config = new Config();
        final EdgeWeights weights = new EdgeWeights();
        final List<Objective> objectives = new ArrayList<>(Objective.REQUIRED);
        Long seed;
        int budget = 18;
        boolean exactCost;
        boolean bench = true;
        boolean quiet;
        boolean help;
        Path out = Path.of("output");
    }

    private Main() { }

    public static void main(String[] args) {
        try {
            Options options = parse(args);
            if (options.help) {
                System.out.println(USAGE);
                return;
            }
            run(options);
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println("Use --help to see the options.");
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Could not read or write a file: " + e);
            System.exit(1);
        }
    }

    private static Options parse(String[] args) {
        Options o = new Options();
        for (int i = 0; i < args.length; i++) {
            String flag = args[i];
            switch (flag) {
                case "--help" -> o.help = true;
                case "--no-bench" -> o.bench = false;
                case "--quiet" -> o.quiet = true;
                case "--exact-cost" -> o.exactCost = true;
                default -> {
                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException("Unknown option or missing value: " + flag);
                    }
                    apply(o, flag, args[++i]);
                }
            }
        }
        o.config.validate();
        return o;
    }

    private static void apply(Options o, String flag, String value) {
        Config c = o.config;
        switch (flag) {
            case "--seed" -> o.seed = Long.parseLong(value);
            case "--rows" -> c.rows = Integer.parseInt(value);
            case "--cols" -> c.cols = Integer.parseInt(value);
            case "--span" -> c.maxSpan = Integer.parseInt(value);
            case "--ends" -> {
                String[] range = value.split("-");
                if (range.length != 2) {
                    throw new IllegalArgumentException("--ends must look like 3-5");
                }
                c.endRowMin = Integer.parseInt(range[0]);
                c.endRowMax = Integer.parseInt(range[1]);
            }
            case "--prob" -> {
                String[] w = value.split(",");
                if (w.length != NodeType.values().length) {
                    throw new IllegalArgumentException("--prob needs five numbers");
                }
                for (NodeType t : NodeType.values()) {
                    c.spawnWeights.put(t, Integer.parseInt(w[t.ordinal()].trim()));
                }
            }
            case "--no-repeat" -> {
                c.noRepeat.clear();
                if (!value.equalsIgnoreCase("none")) {
                    for (String name : value.split(",")) {
                        c.noRepeat.add(NodeType.parse(name.trim()));
                    }
                }
            }
            case "--objective" -> o.objectives.add(Objective.parse(value));
            case "--weight" -> {
                String[] parts = value.split("[:=]");
                if (parts.length != 3) {
                    throw new IllegalArgumentException("--weight must look like mystery:rest=5");
                }
                o.weights.set(NodeType.parse(parts[0]), NodeType.parse(parts[1]),
                        Integer.parseInt(parts[2]));
            }
            case "--long-penalty" -> {
                o.weights.longEdgePenalty = Integer.parseInt(value);
                if (o.weights.longEdgePenalty < 0) {
                    throw new IllegalArgumentException("--long-penalty cannot be negative");
                }
            }
            case "--budget" -> o.budget = Integer.parseInt(value);
            case "--out" -> o.out = Path.of(value);
            default -> throw new IllegalArgumentException("Unknown option: " + flag);
        }
    }

    private static void run(Options o) throws IOException {
        long seed = o.seed != null ? o.seed : new Random().nextInt(1_000_000_000);

        System.out.println("Looking for a bonus map with cheapest cost " + o.budget + "...");
        BudgetSearch.Result bonusMap = BudgetSearch.find(
                o.config, o.weights, o.budget, seed, BONUS_SEARCH_LIMIT, BONUS_SEARCH_MILLIS);
        if (o.exactCost) {
            if (bonusMap == null) {
                throw new IllegalStateException("No map with cheapest cost " + o.budget + " found");
            }
            seed = bonusMap.seed();
        }
        SpireMap map = new MapGenerator(o.config, new Random(seed)).generate();

        Graph list = new AdjacencyListGraph(map);
        PathFinder dfs = new DepthFirstSearch();
        PathFinder bfs = new BreadthFirstSearch();
        Map<Objective, Route> dfsRoutes = new LinkedHashMap<>();
        Map<Objective, Route> bfsRoutes = new LinkedHashMap<>();
        for (Objective objective : o.objectives) {
            dfsRoutes.put(objective, dfs.find(list, map, objective));
            bfsRoutes.put(objective, bfs.find(list, map, objective));
        }
        Route cheapest = Dijkstra.cheapestRoute(map, o.weights);

        heading("MAP (seed " + seed + "): " + map.size() + " nodes, " + map.edgeCount() + " edges");
        System.out.print(TextRenderer.positionTable(map));
        boolean valid = MapValidator.isValid(map, o.config);
        System.out.println("Rule check: " + (valid ? "all rules PASS" : "FAILED (see report)"));

        if (!o.quiet) {
            heading("ADJACENCY LIST");
            System.out.print(TextRenderer.adjacencyList(map));
            heading("ADJACENCY MATRIX");
            System.out.print(TextRenderer.adjacencyMatrix(map));
        }

        heading("ROUTES");
        for (Objective objective : o.objectives) {
            Route a = dfsRoutes.get(objective);
            Route b = bfsRoutes.get(objective);
            System.out.println(objective.name());
            System.out.println("  DFS score " + a.score() + ": " + TextRenderer.path(map, a.path()));
            System.out.println("  BFS score " + b.score() + ": " + TextRenderer.path(map, b.path()));
        }

        Map<Objective, Map<String, Double>> times = null;
        Double dijkstraTime = null;
        if (o.bench) {
            System.out.println("\nTiming the searches (a few seconds)...");
            times = Benchmark.run(map, o.objectives);
            dijkstraTime = Benchmark.dijkstra(map, o.weights);
            heading("RUNTIMES (median microseconds per search)");
            System.out.printf("%-36s", "Objective");
            Benchmark.VARIANTS.forEach(v -> System.out.printf("%14s", v));
            System.out.println();
            for (Objective objective : o.objectives) {
                System.out.printf("%-36s", objective.name());
                for (String v : Benchmark.VARIANTS) {
                    System.out.printf("%14.3f", times.get(objective).get(v));
                }
                System.out.println();
            }
        }

        heading("BONUS: CHEAPEST WEIGHTED ROUTE (budget " + o.budget + ")");
        System.out.println("This map: cost " + cheapest.score()
                + (cheapest.score() <= o.budget ? " (within budget)" : " (over budget)"));
        System.out.println("  " + TextRenderer.weightedPath(map, cheapest.path(), o.weights));
        if (bonusMap == null) {
            System.out.println("No map with cheapest cost exactly " + o.budget + " was found.");
        } else {
            System.out.println("Map with cheapest cost exactly " + o.budget + ": --seed "
                    + bonusMap.seed() + " (found after " + bonusMap.attempts() + " maps)");
            System.out.println("  " + TextRenderer.weightedPath(
                    bonusMap.map(), bonusMap.route().path(), o.weights));
        }

        HtmlReport.Data data = new HtmlReport.Data(o.config, seed, map, o.objectives,
                dfsRoutes, bfsRoutes, times, o.weights, o.budget, cheapest, dijkstraTime,
                bonusMap, Members.load(Path.of("members.csv")));
        Files.createDirectories(o.out);
        write(o.out.resolve("report.html"), HtmlReport.render(data));
        write(o.out.resolve("map.svg"), SvgRenderer.render(map));
        write(o.out.resolve("node_table.txt"), TextRenderer.positionTable(map));
        write(o.out.resolve("adjacency_list.txt"), TextRenderer.adjacencyList(map));
        write(o.out.resolve("adjacency_matrix.csv"), TextRenderer.adjacencyMatrixCsv(map));
        write(o.out.resolve("weighted_adjacency_list.txt"),
                TextRenderer.weightedList(map, o.weights));
        System.out.println("\nFiles written to " + o.out.toAbsolutePath());
    }

    private static void heading(String title) {
        System.out.println("\n=== " + title + " ===");
    }

    private static void write(Path file, String content) throws IOException {
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
