package spire;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

/**
 * Breadth-first search that keeps the best score found so far for every node.
 *
 * <p>All bottom-row nodes enter the queue first. Every edge goes up exactly one row, so the queue
 * releases the whole of row r before any node of row r + 1. When a node leaves the queue all of
 * its parents have already been processed, so its score is final. An ordinary BFS would keep only
 * the first path that reaches a node; here a later, better parent replaces it.
 * O(V + E) on an adjacency list, O(V^2) on an adjacency matrix.
 */
public final class BreadthFirstSearch implements PathFinder {

    @Override
    public String name() {
        return "BFS";
    }

    @Override
    public Route find(Graph graph, SpireMap map, Objective objective) {
        int n = graph.size();
        boolean[] discovered = new boolean[n];
        int[] best = new int[n];      // best score of any route from the bottom to this node
        int[] parent = new int[n];    // previous node on that route (-1 at the bottom)
        Queue<Integer> queue = new ArrayDeque<>();
        int[] counters = new int[2];  // {nodes expanded, edges examined}

        for (int start : map.row(0)) {
            discovered[start] = true;
            best[start] = objective.value(map.node(start));
            parent[start] = -1;
            queue.add(start);
        }

        int goal = -1;
        while (!queue.isEmpty()) {
            int u = queue.remove();
            counters[0]++;
            if (map.isTop(u)) {
                if (goal < 0 || objective.better(best[u], best[goal])) {
                    goal = u;
                }
                continue;
            }
            graph.forEachNeighbor(u, v -> {
                counters[1]++;
                int candidate = best[u] + objective.value(map.node(v));
                if (!discovered[v]) {
                    discovered[v] = true;
                    best[v] = candidate;
                    parent[v] = u;
                    queue.add(v);
                } else if (objective.better(candidate, best[v])) {
                    best[v] = candidate;
                    parent[v] = u;
                }
            });
        }
        if (goal < 0) {
            throw new IllegalStateException("No route reaches the top");
        }

        List<Integer> path = new ArrayList<>();
        for (int u = goal; u >= 0; u = parent[u]) {
            path.add(u);
        }
        Collections.reverse(path);
        return new Route(path, best[goal], counters[0], counters[1]);
    }
}
