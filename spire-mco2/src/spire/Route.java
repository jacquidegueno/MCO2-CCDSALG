package spire;

import java.util.List;

/**
 * The answer produced by a search.
 *
 * @param path          node ids from the bottom row to the top row
 * @param score         number of target nodes on the path (or total weight for Dijkstra)
 * @param nodesExpanded how many nodes the search processed
 * @param edgesExamined how many edges the search looked at
 */
public record Route(List<Integer> path, int score, int nodesExpanded, int edgesExamined) {
}
