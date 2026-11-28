package spire;

import java.util.function.IntConsumer;

/** Adjacency matrix: listing the neighbours of u scans a whole row, O(V). Memory O(V^2). */
public final class AdjacencyMatrixGraph implements Graph {
    private final int[][] matrix;

    public AdjacencyMatrixGraph(SpireMap map) {
        matrix = map.adjacencyMatrix();
    }

    @Override
    public int size() {
        return matrix.length;
    }

    @Override
    public void forEachNeighbor(int u, IntConsumer action) {
        for (int v = 0; v < matrix.length; v++) {
            if (matrix[u][v] != 0) {
                action.accept(v);
            }
        }
    }
}
