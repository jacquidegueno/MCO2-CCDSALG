package spire;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks a finished map against each rule. It deliberately shares no code with the generator,
 * so it is an independent proof that the output is legal.
 */
public final class MapValidator {

    private MapValidator() { }

    /** Rule description -> list of violations (an empty list means the rule passed). */
    public static Map<String, List<String>> check(SpireMap map, Config c) {
        Map<String, List<String>> report = new LinkedHashMap<>();
        List<String> size = add(report, "Grid is " + c.cols + " columns by " + c.rows + " rows");
        List<String> direction = add(report, "Edges are one-way, upward by exactly one row (never horizontal)");
        List<String> span = add(report, "Edges move at most " + c.maxSpan + " columns");
        List<String> crossing = add(report, "No two edges intersect");
        List<String> unique = add(report, "A node's outgoing edges lead to different nodes");
        List<String> ends = add(report,
                "First and last rows have " + c.endRowMin + "-" + c.endRowMax + " nodes");
        List<String> middle = add(report, "Every other row has at least 1 node");
        List<String> first = add(report, "First row is all " + c.firstRowType.label);
        List<String> last = add(report, "Last row is all " + c.lastRowType.label);
        List<String> repeat = add(report, "No consecutive repeat of " + c.noRepeat);
        List<String> connected = add(report,
                "Every node is reachable from the bottom and can reach the top");

        if (map.rows() != c.rows || map.cols() != c.cols) {
            size.add(map.cols() + " x " + map.rows());
        }

        boolean[] hasParent = new boolean[map.size()];
        List<int[]> edges = new ArrayList<>();
        for (Node from : map.nodes()) {
            if (new HashSet<>(map.neighbors(from.id())).size() != map.neighbors(from.id()).size()) {
                unique.add(from.position());
            }
            for (int id : map.neighbors(from.id())) {
                Node to = map.node(id);
                String edge = from.position() + " -> " + to.position();
                edges.add(new int[] {from.id(), id});
                hasParent[id] = true;
                if (to.row() != from.row() + 1) {
                    direction.add(edge);
                }
                if (Math.abs(to.col() - from.col()) > c.maxSpan) {
                    span.add(edge);
                }
                if (from.type() == to.type() && c.noRepeat.contains(to.type())) {
                    repeat.add(edge);
                }
            }
        }

        for (int a = 0; a < edges.size(); a++) {
            for (int b = a + 1; b < edges.size(); b++) {
                Node a1 = map.node(edges.get(a)[0]);
                Node a2 = map.node(edges.get(a)[1]);
                Node b1 = map.node(edges.get(b)[0]);
                Node b2 = map.node(edges.get(b)[1]);
                // Edges between the same two rows cross when their left-right order flips.
                if (a1.row() == b1.row() && (a1.col() - b1.col()) * (a2.col() - b2.col()) < 0) {
                    crossing.add(a1.position() + "->" + a2.position()
                            + " x " + b1.position() + "->" + b2.position());
                }
            }
        }

        for (int r = 0; r < map.rows(); r++) {
            int count = map.row(r).size();
            boolean isEnd = r == 0 || r == map.rows() - 1;
            if (isEnd && (count < c.endRowMin || count > c.endRowMax)) {
                ends.add("F" + (r + 1) + " has " + count);
            }
            if (!isEnd && count < 1) {
                middle.add("F" + (r + 1) + " is empty");
            }
        }

        for (Node n : map.nodes()) {
            if (n.row() == 0 && n.type() != c.firstRowType) {
                first.add(n.position());
            }
            if (n.row() == map.rows() - 1 && n.type() != c.lastRowType) {
                last.add(n.position());
            }
            if (n.row() > 0 && !hasParent[n.id()]) {
                connected.add(n.position() + " has no way in");
            }
            if (n.row() < map.rows() - 1 && map.neighbors(n.id()).isEmpty()) {
                connected.add(n.position() + " is a dead end");
            }
        }
        return report;
    }

    public static boolean isValid(SpireMap map, Config c) {
        return check(map, c).values().stream().allMatch(List::isEmpty);
    }

    private static List<String> add(Map<String, List<String>> report, String rule) {
        List<String> violations = new ArrayList<>();
        report.put(rule, violations);
        return violations;
    }
}
