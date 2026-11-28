package spire;

import java.util.function.IntConsumer;

/** Adjacency list: listing the neighbours of u costs O(outdegree of u). Memory O(V + E). */
public final class AdjacencyListGraph implements Graph {
    private final int[][] list;

    public AdjacencyListGraph(SpireMap map) {
        list = new int[map.size()][];
        for (int u = 0; u < map.size(); u++) {
            list[u] = map.neighbors(u).stream().mapToInt(Integer::intValue).toArray();
        }
    }

    @Override
    public int size() {
        return list.length;
    }

    @Override
    public void forEachNeighbor(int u, IntConsumer action) {
        for (int v : list[u]) {
            action.accept(v);
        }
    }
}
