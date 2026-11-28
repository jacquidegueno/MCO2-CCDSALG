package spire;

/** Bonus: the cost of walking along an edge, taken from the table in the specification. */
public final class EdgeWeights {
    private final int[][] table = new int[NodeType.values().length][NodeType.values().length];

    /** Added when an edge spans two (or more) columns. */
    public int longEdgePenalty = 1;

    public EdgeWeights() {
        // The specification's table does not list Mystery -> Mystery (nor the same-type pairs the
        // map rules forbid). We assume weight 1 for anything unlisted.
        for (NodeType from : NodeType.values()) {
            for (NodeType to : NodeType.values()) {
                set(from, to, 1);
            }
        }
        NodeType t = NodeType.TREASURE;
        NodeType y = NodeType.MYSTERY;
        NodeType r = NodeType.REST;
        NodeType m = NodeType.MERCHANT;

        set(t, y, 1);  set(y, t, 1);                                   // Treasure <-> Mystery
        set(t, r, 2);  set(t, m, 2);                                   // Treasure -> Rest/Merchant
        set(r, t, 2);  set(r, y, 2);  set(m, t, 2);  set(m, y, 2);     // Rest/Merchant -> Treasure/Mystery
        set(y, r, 3);  set(y, m, 3);                                   // Mystery -> Rest/Merchant
        set(r, m, 4);  set(m, r, 4);                                   // Rest <-> Merchant
        // Enemy -> any and any -> Enemy stay at 1.
    }

    public void set(NodeType from, NodeType to, int weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("Dijkstra's algorithm needs non-negative weights");
        }
        table[from.ordinal()][to.ordinal()] = weight;
    }

    /** True while no weight or penalty has been changed. */
    public boolean isSpecification() {
        EdgeWeights original = new EdgeWeights();
        return longEdgePenalty == original.longEdgePenalty
                && java.util.Arrays.deepEquals(table, original.table);
    }

    /** Weight between two types before any distance penalty. */
    public int base(NodeType from, NodeType to) {
        return table[from.ordinal()][to.ordinal()];
    }

    public int weight(Node from, Node to) {
        boolean longEdge = Math.abs(from.col() - to.col()) >= 2;
        return base(from.type(), to.type()) + (longEdge ? longEdgePenalty : 0);
    }
}
