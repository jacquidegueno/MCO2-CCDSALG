package spire;

/** A search that finds the best bottom-to-top route for an objective. */
public interface PathFinder {
    String name();

    Route find(Graph graph, SpireMap map, Objective objective);
}
