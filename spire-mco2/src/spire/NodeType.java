package spire;

/** The five room types, with the base spawn weight (in percent) from the specification. */
public enum NodeType {
    ENEMY("E", "Enemy", 40, "#e57373"),
    MYSTERY("?", "Mystery", 25, "#ba68c8"),
    TREASURE("T", "Treasure", 15, "#ffd54f"),
    REST("R", "Rest", 15, "#81c784"),
    MERCHANT("M", "Merchant", 5, "#64b5f6");

    public final String symbol;
    public final String label;
    public final int defaultWeight;
    public final String color;

    NodeType(String symbol, String label, int defaultWeight, String color) {
        this.symbol = symbol;
        this.label = label;
        this.defaultWeight = defaultWeight;
        this.color = color;
    }

    /** Accepts the full name or the symbol, ignoring case (e.g. "merchant" or "M"). */
    public static NodeType parse(String text) {
        for (NodeType t : values()) {
            if (t.name().equalsIgnoreCase(text) || t.symbol.equalsIgnoreCase(text)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown node type: " + text);
    }
}
