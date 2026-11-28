package spire;

/**
 * One room on the map.
 *
 * @param id   index used by the adjacency list and matrix (0, 1, 2, ... bottom-up, left to right)
 * @param row  0-based row; row 0 is the bottom floor (shown to the user as F1)
 * @param col  0-based column (shown to the user as C1)
 * @param type the kind of room
 */
public record Node(int id, int row, int col, NodeType type) {

    /** Human-readable position such as "F1-C3". */
    public String position() {
        return "F" + (row + 1) + "-C" + (col + 1);
    }
}
