package spire;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The generated map: a directed acyclic graph whose edges always go from one row to the next.
 * Nodes are stored in id order and each node keeps its outgoing neighbours (the adjacency list).
 */
public final class SpireMap {
    private final int rows;
    private final int cols;
    private final List<Node> nodes = new ArrayList<>();
    private final List<List<Integer>> outgoing = new ArrayList<>();
    private final List<List<Integer>> byRow = new ArrayList<>();
    private final Node[][] grid;

    public SpireMap(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.grid = new Node[rows][cols];
        for (int r = 0; r < rows; r++) {
            byRow.add(new ArrayList<>());
        }
    }

    public Node addNode(int row, int col, NodeType type) {
        if (grid[row][col] != null) {
            throw new IllegalStateException("Cell already occupied: row " + row + ", col " + col);
        }
        Node node = new Node(nodes.size(), row, col, type);
        nodes.add(node);
        outgoing.add(new ArrayList<>());
        byRow.get(row).add(node.id());
        grid[row][col] = node;
        return node;
    }

    /** Adds the one-way edge from -> to. */
    public void addEdge(int from, int to) {
        outgoing.get(from).add(to);
        Collections.sort(outgoing.get(from));
    }

    public int rows() { return rows; }

    public int cols() { return cols; }

    public int size() { return nodes.size(); }

    public Node node(int id) { return nodes.get(id); }

    public List<Node> nodes() { return Collections.unmodifiableList(nodes); }

    /** The node at a grid cell, or null if the cell is empty. */
    public Node at(int row, int col) { return grid[row][col]; }

    public List<Integer> neighbors(int id) { return Collections.unmodifiableList(outgoing.get(id)); }

    public List<Integer> row(int r) { return Collections.unmodifiableList(byRow.get(r)); }

    public boolean isTop(int id) { return nodes.get(id).row() == rows - 1; }

    public int edgeCount() { return outgoing.stream().mapToInt(List::size).sum(); }

    /** matrix[u][v] is 1 when there is a directed edge u -> v, otherwise 0. */
    public int[][] adjacencyMatrix() {
        int[][] matrix = new int[size()][size()];
        for (int u = 0; u < size(); u++) {
            for (int v : outgoing.get(u)) {
                matrix[u][v] = 1;
            }
        }
        return matrix;
    }

    /** Number of different bottom-to-top routes, counted row by row without listing them. */
    public BigInteger countRoutes() {
        BigInteger[] ways = new BigInteger[size()];
        for (int u = size() - 1; u >= 0; u--) {       // higher ids are never below lower ids
            ways[u] = isTop(u) ? BigInteger.ONE : BigInteger.ZERO;
            for (int v : outgoing.get(u)) {
                ways[u] = ways[u].add(ways[v]);
            }
        }
        BigInteger total = BigInteger.ZERO;
        for (int start : byRow.get(0)) {
            total = total.add(ways[start]);
        }
        return total;
    }
}
