package spire;

import java.util.List;
import java.util.stream.Collectors;

/** Plain-text versions of the tables, used for the console and the output files. */
public final class TextRenderer {

    private TextRenderer() { }

    /** Requirement 2: which type of node was generated at which position (top floor first). */
    public static String positionTable(SpireMap map) {
        StringBuilder out = new StringBuilder("Floor ");
        for (int c = 0; c < map.cols(); c++) {
            out.append(String.format("| %-7s", "C" + (c + 1)));
        }
        out.append('\n').append("-".repeat(6 + 9 * map.cols())).append('\n');
        for (int r = map.rows() - 1; r >= 0; r--) {
            out.append(String.format("F%-5d", r + 1));
            for (int c = 0; c < map.cols(); c++) {
                Node n = map.at(r, c);
                String cell = n == null ? "." : n.type().symbol + "(" + n.id() + ")";
                out.append(String.format("| %-7s", cell));
            }
            out.append('\n');
        }
        out.append("E=Enemy  ?=Mystery  T=Treasure  R=Rest  M=Merchant  (number) = node id  . = empty\n");
        return out.toString();
    }

    /** "n12 E F3-C4" */
    public static String describe(Node n) {
        return "n" + n.id() + " " + n.type().symbol + " " + n.position();
    }

    public static String adjacencyList(SpireMap map) {
        StringBuilder out = new StringBuilder();
        for (Node n : map.nodes()) {
            String targets = map.neighbors(n.id()).stream()
                    .map(v -> "n" + v)
                    .collect(Collectors.joining(", "));
            out.append(String.format("n%-3d %s %-7s -> [%s]%n",
                    n.id(), n.type().symbol, n.position(), targets));
        }
        return out.toString();
    }

    public static String adjacencyMatrix(SpireMap map) {
        int[][] matrix = map.adjacencyMatrix();
        int width = String.valueOf(map.size() - 1).length() + 1;
        StringBuilder out = new StringBuilder(" ".repeat(width));
        for (int v = 0; v < map.size(); v++) {
            out.append(String.format("%" + width + "d", v));
        }
        out.append('\n');
        for (int u = 0; u < map.size(); u++) {
            out.append(String.format("%" + width + "d", u));
            for (int v = 0; v < map.size(); v++) {
                out.append(String.format("%" + width + "d", matrix[u][v]));
            }
            out.append('\n');
        }
        return out.toString();
    }

    /** The adjacency matrix as CSV, with node ids as row and column headers. */
    public static String adjacencyMatrixCsv(SpireMap map) {
        int[][] matrix = map.adjacencyMatrix();
        StringBuilder out = new StringBuilder("from/to");
        for (int v = 0; v < map.size(); v++) {
            out.append(",n").append(v);
        }
        out.append('\n');
        for (int u = 0; u < map.size(); u++) {
            out.append('n').append(u);
            for (int v = 0; v < map.size(); v++) {
                out.append(',').append(matrix[u][v]);
            }
            out.append('\n');
        }
        return out.toString();
    }

    /** Bonus: the adjacency list with the weight of every edge. */
    public static String weightedList(SpireMap map, EdgeWeights weights) {
        StringBuilder out = new StringBuilder();
        for (Node n : map.nodes()) {
            String targets = map.neighbors(n.id()).stream()
                    .map(v -> "n" + v + ":" + weights.weight(n, map.node(v)))
                    .collect(Collectors.joining(", "));
            out.append(String.format("n%-3d %s %-7s -> [%s]%n",
                    n.id(), n.type().symbol, n.position(), targets));
        }
        return out.toString();
    }

    public static String path(SpireMap map, List<Integer> ids) {
        return ids.stream()
                .map(id -> describe(map.node(id)))
                .collect(Collectors.joining(" -> "));
    }

    /** Path with the weight of each step written between the nodes. */
    public static String weightedPath(SpireMap map, List<Integer> ids, EdgeWeights weights) {
        StringBuilder out = new StringBuilder(describe(map.node(ids.get(0))));
        for (int i = 1; i < ids.size(); i++) {
            Node from = map.node(ids.get(i - 1));
            Node to = map.node(ids.get(i));
            out.append(" -(").append(weights.weight(from, to)).append(")-> ").append(describe(to));
        }
        return out.toString();
    }
}
