package spire;

import java.util.List;
import java.util.stream.Collectors;

/** Plain-text versions of the tables, used for the console and the output files. */
public final class TextRenderer {

    /** How many route steps are printed on one line before the route wraps. */
    private static final int STEPS_PER_LINE = 4;

    /** The matrix columns are printed in blocks of this many, to make rows easier to follow. */
    private static final int MATRIX_GROUP = 5;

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

    /**
     * Compact adjacency matrix for the console: '1' is an edge, '.' is no edge, one character
     * per cell, so a 75-node map fits in about 95 characters instead of wrapping.
     * Column numbers are written vertically above the grid (tens digit on top, ones below).
     * The full-size version is still saved as adjacency_matrix.csv.
     */
    public static String adjacencyMatrix(SpireMap map) {
        int[][] matrix = map.adjacencyMatrix();
        int n = map.size();
        int idDigits = String.valueOf(n - 1).length();
        int labelWidth = idDigits + 1;                       // "n" plus the digits of the id
        String indent = " ".repeat(labelWidth + 2);          // same width as "n12 |"
        StringBuilder out = new StringBuilder();

        // Column numbers, written top to bottom (e.g. 12 -> '1' above '2').
        for (int place = idDigits - 1; place >= 0; place--) {
            out.append(indent);
            for (int v = 0; v < n; v++) {
                out.append(gap(v)).append(digitAt(v, place));
            }
            out.append('\n');
        }

        // One line per node: its label, then its row of the matrix.
        for (int u = 0; u < n; u++) {
            out.append(String.format("%" + labelWidth + "s |", "n" + u));
            for (int v = 0; v < n; v++) {
                out.append(gap(v)).append(matrix[u][v] == 1 ? '1' : '.');
            }
            out.append('\n');
        }
        out.append("Row = from node, column = to node.  1 = edge, . = no edge.\n");
        return out.toString();
    }

    /** A space before every MATRIX_GROUP-th column (but not before column 0). */
    private static String gap(int column) {
        return column > 0 && column % MATRIX_GROUP == 0 ? " " : "";
    }

    /** The digit of {@code number} at the given place (0 = ones, 1 = tens, ...); blank for leading zeros. */
    private static char digitAt(int number, int place) {
        int divisor = 1;
        for (int i = 0; i < place; i++) {
            divisor *= 10;
        }
        if (place > 0 && number < divisor) {
            return ' ';
        }
        return (char) ('0' + (number / divisor) % 10);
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

    /**
     * A route, wrapped after every STEPS_PER_LINE nodes so no node is ever cut in half.
     * Continuation lines are indented by four spaces.
     */
    public static String path(SpireMap map, List<Integer> ids) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                out.append(i % STEPS_PER_LINE == 0 ? " ->\n    " : " -> ");
            }
            out.append(describe(map.node(ids.get(i))));
        }
        return out.toString();
    }

    /** Path with the weight of each step written between the nodes, wrapped the same way. */
    public static String weightedPath(SpireMap map, List<Integer> ids, EdgeWeights weights) {
        StringBuilder out = new StringBuilder(describe(map.node(ids.get(0))));
        for (int i = 1; i < ids.size(); i++) {
            Node from = map.node(ids.get(i - 1));
            Node to = map.node(ids.get(i));
            out.append(" -(").append(weights.weight(from, to)).append(")->");
            out.append(i % STEPS_PER_LINE == 0 ? "\n    " : " ");
            out.append(describe(to));
        }
        return out.toString();
    }
}
