package spire;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Bonus: the cheapest route from any bottom node to any top node.
 * DFS and BFS ignore edge weights, so the weighted problem uses Dijkstra's algorithm:
 * O((V + E) log V) with a binary heap.
 */
public final class Dijkstra {

    private Dijkstra() { }

    private record Entry(int cost, int node) { }

    public static Route cheapestRoute(SpireMap map, EdgeWeights weights) {
        int[] cost = new int[map.size()];
        int[] parent = new int[map.size()];
        boolean[] done = new boolean[map.size()];
        Arrays.fill(cost, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);
        PriorityQueue<Entry> heap = new PriorityQueue<>(
                (a, b) -> a.cost() != b.cost()
                        ? Integer.compare(a.cost(), b.cost())
                        : Integer.compare(a.node(), b.node()));

        for (int start : map.row(0)) {
            cost[start] = 0;
            heap.add(new Entry(0, start));
        }

        int expanded = 0;
        int examined = 0;
        while (!heap.isEmpty()) {
            int u = heap.remove().node();
            if (done[u]) {
                continue;                       // an out-of-date heap entry
            }
            done[u] = true;
            expanded++;
            if (map.isTop(u)) {                 // first top node removed is the cheapest
                List<Integer> path = new ArrayList<>();
                for (int v = u; v >= 0; v = parent[v]) {
                    path.add(v);
                }
                Collections.reverse(path);
                return new Route(path, cost[u], expanded, examined);
            }
            for (int v : map.neighbors(u)) {
                examined++;
                int candidate = cost[u] + weights.weight(map.node(u), map.node(v));
                if (candidate < cost[v]) {
                    cost[v] = candidate;
                    parent[v] = u;
                    heap.add(new Entry(candidate, v));
                }
            }
        }
        throw new IllegalStateException("No route reaches the top");
    }
}
