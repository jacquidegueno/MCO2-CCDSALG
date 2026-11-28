package spire;

import java.util.ArrayList;
import java.util.List;

/**
 * Depth-first search with memoisation.
 *
 * <p>The search dives to the top first and computes answers while backtracking:
 * best(u) = value(u) + the best of best(v) over every neighbour v of u.
 * The map has no cycles, so once a node is finished its answer is final and is reused instead of
 * being searched again. Each node and edge is therefore handled once: O(V + E) on an adjacency
 * list, O(V^2) on an adjacency matrix.
 */
public final class DepthFirstSearch implements PathFinder {

    @Override
    public String name() {
        return "DFS";
    }

    @Override
    public Route find(Graph graph, SpireMap map, Objective objective) {
        Search search = new Search(graph, map, objective);
        int bestStart = -1;
        for (int start : map.row(0)) {
            if (!search.visited[start]) {
                search.visit(start);
            }
            if (search.reachesTop[start] && (bestStart < 0
                    || objective.better(search.best[start], search.best[bestStart]))) {
                bestStart = start;
            }
        }
        if (bestStart < 0) {
            throw new IllegalStateException("No route reaches the top");
        }
        List<Integer> path = new ArrayList<>();
        for (int u = bestStart; u >= 0; u = search.next[u]) {
            path.add(u);
        }
        return new Route(path, search.best[bestStart], search.nodesExpanded, search.edgesExamined);
    }

    /** The bookkeeping for one run. */
    private static final class Search {
        final Graph graph;
        final SpireMap map;
        final Objective objective;
        final boolean[] visited;
        final boolean[] reachesTop;
        final int[] best;   // best score of any route from this node up to the top
        final int[] next;   // the neighbour that achieves it (-1 at the top)
        int nodesExpanded;
        int edgesExamined;

        Search(Graph graph, SpireMap map, Objective objective) {
            this.graph = graph;
            this.map = map;
            this.objective = objective;
            visited = new boolean[graph.size()];
            reachesTop = new boolean[graph.size()];
            best = new int[graph.size()];
            next = new int[graph.size()];
        }

        void visit(int u) {
            visited[u] = true;
            nodesExpanded++;
            next[u] = -1;
            int own = objective.value(map.node(u));
            if (map.isTop(u)) {
                reachesTop[u] = true;
                best[u] = own;
                return;
            }
            graph.forEachNeighbor(u, v -> {
                edgesExamined++;
                if (!visited[v]) {
                    visit(v);
                }
                if (reachesTop[v]) {
                    int candidate = own + best[v];
                    if (!reachesTop[u] || objective.better(candidate, best[u])) {
                        reachesTop[u] = true;
                        best[u] = candidate;
                        next[u] = v;
                    }
                }
            });
        }
    }
}
