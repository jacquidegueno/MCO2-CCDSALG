package spire;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Builds a random map that satisfies every rule, in three steps:
 * <ol>
 *   <li>choose which columns are occupied on each row,</li>
 *   <li>join each pair of neighbouring rows with non-crossing edges,</li>
 *   <li>give every node a type, from the bottom row upward.</li>
 * </ol>
 *
 * <p><b>Why the edges never cross.</b> Number the nodes of two neighbouring rows from left to
 * right. Edge (i, j) joins the i-th lower node to the j-th upper node. We walk from (0, 0) to the
 * last pair, each step increasing i, j, or both by one, and add an edge at every pair visited.
 * Because i and j never decrease, no two edges can cross; because neither is ever skipped, every
 * lower node gets a way up and every upper node can be reached. A step is only allowed if the two
 * columns are at most {@code maxSpan} apart.
 */
public final class MapGenerator {
    private static final int ROW_ATTEMPTS = 200;
    private static final int MAP_ATTEMPTS = 2000;
    private static final int[][] STEPS = {{1, 1}, {1, 0}, {0, 1}};

    private final Config config;
    private final Random random;

    public MapGenerator(Config config, Random random) {
        config.validate();
        this.config = config;
        this.random = random;
    }

    public SpireMap generate() {
        for (int attempt = 0; attempt < MAP_ATTEMPTS; attempt++) {
            SpireMap map = tryGenerate();
            if (map != null) {
                return map;
            }
        }
        throw new IllegalStateException(
                "Could not build a map with these settings; try a larger span or a wider row range.");
    }

    /** One attempt; returns null if some row could not be connected to the one below it. */
    private SpireMap tryGenerate() {
        List<int[]> columns = new ArrayList<>();
        List<List<int[]>> links = new ArrayList<>();   // links.get(r) joins row r to row r + 1

        columns.add(pickColumns(allColumns(), config.endRowMin, config.endRowMax));
        for (int r = 1; r < config.rows; r++) {
            boolean isLast = r == config.rows - 1;
            int[] below = columns.get(r - 1);
            List<Integer> candidates = reachableColumns(below);
            int min = isLast ? config.endRowMin : 1;
            int max = isLast ? config.endRowMax : config.cols;
            if (candidates.size() < min) {
                return null;
            }
            boolean connected = false;
            for (int attempt = 0; attempt < ROW_ATTEMPTS && !connected; attempt++) {
                int[] above = pickColumns(candidates, min, max);
                List<int[]> edges = connect(below, above);
                if (edges != null) {
                    columns.add(above);
                    links.add(edges);
                    connected = true;
                }
            }
            if (!connected) {
                return null;
            }
        }
        return assemble(columns, links);
    }

    private List<Integer> allColumns() {
        List<Integer> all = new ArrayList<>();
        for (int c = 0; c < config.cols; c++) {
            all.add(c);
        }
        return all;
    }

    /** Columns on the next row that at least one node of this row is close enough to reach. */
    private List<Integer> reachableColumns(int[] below) {
        List<Integer> result = new ArrayList<>();
        for (int c = 0; c < config.cols; c++) {
            for (int b : below) {
                if (Math.abs(c - b) <= config.maxSpan) {
                    result.add(c);
                    break;
                }
            }
        }
        return result;
    }

    /** Picks a random count between min and max, then that many distinct columns, sorted. */
    private int[] pickColumns(List<Integer> candidates, int min, int max) {
        int upper = Math.min(max, candidates.size());
        int count = min + random.nextInt(upper - min + 1);
        List<Integer> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled, random);
        return shuffled.subList(0, count).stream().mapToInt(Integer::intValue).sorted().toArray();
    }

    /**
     * Random non-crossing edges covering both rows, or null if none exist.
     * Each edge is {index in lower row, index in upper row}.
     */
    private List<int[]> connect(int[] below, int[] above) {
        int m = below.length;
        int n = above.length;

        // finishable[i][j]: the pair (i, j) is a legal edge from which the walk can reach the end.
        boolean[][] finishable = new boolean[m][n];
        for (int i = m - 1; i >= 0; i--) {
            for (int j = n - 1; j >= 0; j--) {
                if (Math.abs(below[i] - above[j]) > config.maxSpan) {
                    continue;
                }
                if (i == m - 1 && j == n - 1) {
                    finishable[i][j] = true;
                    continue;
                }
                for (int[] s : STEPS) {
                    int ni = i + s[0];
                    int nj = j + s[1];
                    if (ni < m && nj < n && finishable[ni][nj]) {
                        finishable[i][j] = true;
                    }
                }
            }
        }
        if (!finishable[0][0]) {
            return null;
        }

        List<int[]> edges = new ArrayList<>();
        int i = 0;
        int j = 0;
        edges.add(new int[] {i, j});
        while (i != m - 1 || j != n - 1) {
            List<int[]> options = new ArrayList<>();
            for (int[] s : STEPS) {
                int ni = i + s[0];
                int nj = j + s[1];
                if (ni < m && nj < n && finishable[ni][nj]) {
                    options.add(new int[] {ni, nj});
                }
            }
            int[] next = options.get(random.nextInt(options.size()));
            i = next[0];
            j = next[1];
            edges.add(next);
        }
        return edges;
    }

    /** Assigns types bottom-up (so every parent is already typed) and creates the graph. */
    private SpireMap assemble(List<int[]> columns, List<List<int[]>> links) {
        SpireMap map = new SpireMap(config.rows, config.cols);
        int[] previousIds = null;
        for (int r = 0; r < config.rows; r++) {
            int[] cols = columns.get(r);
            int[] ids = new int[cols.length];
            for (int j = 0; j < cols.length; j++) {
                List<NodeType> parentTypes = new ArrayList<>();
                if (r > 0) {
                    for (int[] edge : links.get(r - 1)) {
                        if (edge[1] == j) {
                            parentTypes.add(map.node(previousIds[edge[0]]).type());
                        }
                    }
                }
                ids[j] = map.addNode(r, cols[j], chooseType(r, parentTypes)).id();
            }
            if (r > 0) {
                for (int[] edge : links.get(r - 1)) {
                    map.addEdge(previousIds[edge[0]], ids[edge[1]]);
                }
            }
            previousIds = ids;
        }
        return map;
    }

    /**
     * Weighted random choice among the types that are legal here. Illegal types are removed
     * before drawing, so the remaining types keep their proportions to one another.
     */
    private NodeType chooseType(int row, List<NodeType> parentTypes) {
        if (row == 0) {
            return config.firstRowType;
        }
        if (row == config.rows - 1) {
            return config.lastRowType;
        }
        List<NodeType> allowed = new ArrayList<>();
        int total = 0;
        for (NodeType type : NodeType.values()) {
            boolean repeatsParent = config.noRepeat.contains(type) && parentTypes.contains(type);
            // Every node just below the top leads into it, so it cannot share a restricted top type.
            boolean repeatsTop = row == config.rows - 2
                    && type == config.lastRowType && config.noRepeat.contains(type);
            if (!repeatsParent && !repeatsTop && config.spawnWeights.get(type) > 0) {
                allowed.add(type);
                total += config.spawnWeights.get(type);
            }
        }
        int roll = random.nextInt(total);
        for (NodeType type : allowed) {
            roll -= config.spawnWeights.get(type);
            if (roll < 0) {
                return type;
            }
        }
        throw new AssertionError("unreachable");
    }
}
