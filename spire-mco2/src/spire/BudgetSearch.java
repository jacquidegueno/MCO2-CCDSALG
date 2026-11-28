package spire;

import java.util.Random;

/** Bonus: looks for a random map whose cheapest route costs exactly the target (18 by default). */
public final class BudgetSearch {

    private BudgetSearch() { }

    /**
     * @param seed     passing this to {@code --seed} rebuilds the same map
     * @param attempts how many maps were generated before one matched
     */
    public record Result(SpireMap map, Route route, long seed, int attempts) { }

    /**
     * Tries seeds firstSeed, firstSeed + 1, ... and returns null if none matches within
     * {@code maxAttempts} maps or {@code maxMillis} milliseconds (large maps are slow to search).
     */
    public static Result find(Config config, EdgeWeights weights, int target,
                              long firstSeed, int maxAttempts, long maxMillis) {
        if (!possible(config, weights, target)) {
            return null;
        }
        long start = System.nanoTime();
        for (int i = 0; i < maxAttempts
                && System.nanoTime() - start < maxMillis * 1_000_000; i++) {
            long seed = firstSeed + i;
            SpireMap map = new MapGenerator(config, new Random(seed)).generate();
            Route route = Dijkstra.cheapestRoute(map, weights);
            if (route.score() == target) {
                return new Result(map, route, seed, i + 1);
            }
        }
        return null;
    }

    /** A route takes rows - 1 steps, which limits how cheap or expensive it can ever be. */
    private static boolean possible(Config config, EdgeWeights weights, int target) {
        int lowest = Integer.MAX_VALUE;
        int highest = 0;
        for (NodeType from : NodeType.values()) {
            for (NodeType to : NodeType.values()) {
                lowest = Math.min(lowest, weights.base(from, to));
                highest = Math.max(highest, weights.base(from, to));
            }
        }
        long steps = config.rows - 1;
        return target >= steps * lowest
                && target <= steps * (highest + weights.longEdgePenalty);
    }
}
