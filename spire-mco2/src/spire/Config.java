package spire;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Every tunable rule of the map lives here, so a parameter can be changed in one place
 * (or from the command line) without touching the algorithms.
 */
public final class Config {
    public int rows = 12;                 // floors, bottom to top
    public int cols = 8;                  // grid width
    public int maxSpan = 2;               // an edge may move at most this many columns
    public int endRowMin = 3;             // fewest nodes on the first and last rows
    public int endRowMax = 5;             // most nodes on the first and last rows
    public NodeType firstRowType = NodeType.ENEMY;
    public NodeType lastRowType = NodeType.REST;

    /** Types that may not appear on both ends of an edge (same type twice in a row). */
    public final Set<NodeType> noRepeat =
            EnumSet.of(NodeType.REST, NodeType.TREASURE, NodeType.MERCHANT);

    /** Relative spawn weights. With the defaults they are exactly the percentages in the spec. */
    public final Map<NodeType, Integer> spawnWeights = new EnumMap<>(NodeType.class);

    public Config() {
        for (NodeType t : NodeType.values()) {
            spawnWeights.put(t, t.defaultWeight);
        }
    }

    /** Rejects settings for which no legal map could exist, with a readable message. */
    public void validate() {
        require(rows >= 2, "rows must be at least 2");
        require(cols >= 1, "cols must be at least 1");
        require(maxSpan >= 0, "span cannot be negative");
        require(endRowMin >= 1 && endRowMin <= endRowMax, "first/last row range is invalid");
        require(endRowMin <= cols, "first/last row minimum exceeds the number of columns");
        for (int w : spawnWeights.values()) {
            require(w >= 0, "spawn weights cannot be negative");
        }
        // A node must always have some legal type, so at least one repeatable type must be able to spawn.
        boolean hasFallback = spawnWeights.entrySet().stream()
                .anyMatch(e -> e.getValue() > 0 && !noRepeat.contains(e.getKey()));
        require(hasFallback, "At least one type that is allowed to repeat needs a spawn weight above 0");
        require(rows > 2 || firstRowType != lastRowType || !noRepeat.contains(lastRowType),
                "With 2 rows, the first and last row cannot share a type that may not repeat");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
