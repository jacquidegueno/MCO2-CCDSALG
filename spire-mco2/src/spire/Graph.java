package spire;

import java.util.function.IntConsumer;

/**
 * What a search needs from a graph. Both required representations implement it, so the same
 * DFS and BFS code runs on either one and their running times can be compared fairly.
 */
public interface Graph {
    int size();

    /** Calls {@code action} for every node v that has an edge u -> v, in increasing order of v. */
    void forEachNeighbor(int u, IntConsumer action);
}
