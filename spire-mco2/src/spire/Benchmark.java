package spire;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Times the searches. A single run lasts only microseconds and Java speeds code up while it runs,
 * so we (1) warm everything up first, (2) time batches of many runs, (3) alternate between the
 * competing algorithms, and (4) report the median batch, which ignores random pauses.
 */
public final class Benchmark {
    private static final int WARMUP_RUNS = 20_000;
    private static final int SAMPLES = 31;
    private static final int BATCH = 1_000;

    /** Results are added here so the compiler cannot skip the work being timed. */
    private static volatile long sink;

    private Benchmark() { }

    /** Names of the four variants, in table order. */
    public static final List<String> VARIANTS =
            List.of("DFS (list)", "BFS (list)", "DFS (matrix)", "BFS (matrix)");

    /** Median microseconds per run: objective -> variant -> time. */
    public static Map<Objective, Map<String, Double>> run(SpireMap map, List<Objective> objectives) {
        Graph list = new AdjacencyListGraph(map);
        Graph matrix = new AdjacencyMatrixGraph(map);
        PathFinder dfs = new DepthFirstSearch();
        PathFinder bfs = new BreadthFirstSearch();

        Map<Objective, List<Supplier<Route>>> tasks = new LinkedHashMap<>();
        for (Objective o : objectives) {
            tasks.put(o, List.of(
                    () -> dfs.find(list, map, o),
                    () -> bfs.find(list, map, o),
                    () -> dfs.find(matrix, map, o),
                    () -> bfs.find(matrix, map, o)));
        }

        // Warm up every task before timing any of them, so none is favoured by running later.
        for (int round = 0; round < 4; round++) {
            for (List<Supplier<Route>> group : tasks.values()) {
                for (Supplier<Route> task : group) {
                    time(task, WARMUP_RUNS / 4);
                }
            }
        }

        Map<Objective, Map<String, Double>> results = new LinkedHashMap<>();
        for (Map.Entry<Objective, List<Supplier<Route>>> entry : tasks.entrySet()) {
            List<Supplier<Route>> group = entry.getValue();
            double[][] samples = new double[group.size()][SAMPLES];
            for (int s = 0; s < SAMPLES; s++) {
                for (int k = 0; k < group.size(); k++) {
                    int variant = (k + s) % group.size();   // rotate who goes first
                    samples[variant][s] = time(group.get(variant), BATCH);
                }
            }
            Map<String, Double> row = new LinkedHashMap<>();
            for (int v = 0; v < group.size(); v++) {
                row.put(VARIANTS.get(v), median(samples[v]));
            }
            results.put(entry.getKey(), row);
        }
        return results;
    }

    /** Bonus: median microseconds for one Dijkstra run. */
    public static double dijkstra(SpireMap map, EdgeWeights weights) {
        Supplier<Route> task = () -> Dijkstra.cheapestRoute(map, weights);
        time(task, WARMUP_RUNS);
        double[] samples = new double[SAMPLES];
        for (int s = 0; s < SAMPLES; s++) {
            samples[s] = time(task, BATCH);
        }
        return median(samples);
    }

    /** Average microseconds per call over {@code runs} calls. */
    private static double time(Supplier<Route> task, int runs) {
        long total = 0;
        long start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            total += task.get().score();
        }
        long elapsed = System.nanoTime() - start;
        sink += total;
        return elapsed / 1_000.0 / runs;
    }

    private static double median(double[] values) {
        double[] copy = values.clone();
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }
}
