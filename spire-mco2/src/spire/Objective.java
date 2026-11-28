package spire;

import java.util.List;

/** What a route should optimise: the most, or the fewest, nodes of one type. */
public record Objective(String name, NodeType target, boolean maximize) {

    /** The four routes required by the specification. */
    public static final List<Objective> REQUIRED = List.of(
            new Objective("a. Most treasure", NodeType.TREASURE, true),
            new Objective("b. Most mystery", NodeType.MYSTERY, true),
            new Objective("c. Safest (fewest enemies)", NodeType.ENEMY, false),
            new Objective("d. Most dangerous (most enemies)", NodeType.ENEMY, true));

    /** Contribution of one node to a route's score. */
    public int value(Node node) {
        return node.type() == target ? 1 : 0;
    }

    /** True when score {@code a} is strictly better than score {@code b}. */
    public boolean better(int a, int b) {
        return maximize ? a > b : a < b;
    }

    /** Parses a custom objective written as "max:merchant" or "min:rest". */
    public static Objective parse(String text) {
        String[] parts = text.split(":");
        if (parts.length != 2
                || !(parts[0].equalsIgnoreCase("max") || parts[0].equalsIgnoreCase("min"))) {
            throw new IllegalArgumentException("Objective must look like max:merchant or min:rest");
        }
        boolean max = parts[0].equalsIgnoreCase("max");
        NodeType type = NodeType.parse(parts[1]);
        return new Objective((max ? "Most " : "Fewest ") + type.label.toLowerCase(), type, max);
    }
}
