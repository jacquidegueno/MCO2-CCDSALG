package spire;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Builds the results document (open it in a browser and use Print -> Save as PDF). */
public final class HtmlReport {

    private HtmlReport() { }

    /** Everything the report shows. {@code times} and {@code bonusMap} may be null. */
    public record Data(
            Config config,
            long seed,
            SpireMap map,
            List<Objective> objectives,
            Map<Objective, Route> dfs,
            Map<Objective, Route> bfs,
            Map<Objective, Map<String, Double>> times,
            EdgeWeights weights,
            int budget,
            Route cheapest,
            Double dijkstraTime,
            BudgetSearch.Result bonusMap,
            List<Members.Member> members) { }

    public static String render(Data d) {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html>\n<html lang=\"en\"><head><meta charset=\"utf-8\">")
         .append("<title>MCO2 Results</title><style>\n")
         .append("body{font-family:Segoe UI,Arial,sans-serif;max-width:900px;margin:24px auto;padding:0 16px;color:#222;line-height:1.45}\n")
         .append("table{border-collapse:collapse;margin:8px 0 16px}th,td{border:1px solid #999;padding:4px 8px;text-align:left;vertical-align:top}\n")
         .append("th{background:#eee}pre{background:#f5f5f5;padding:10px;font-size:11px;white-space:pre-wrap}\n")
         .append(".matrix{table-layout:fixed;font-size:7px}.matrix th,.matrix td{padding:0;text-align:center;width:11px;height:11px;overflow:hidden}\n")
         .append(".matrix td.one{background:#1565c0;color:#fff}.scroll{overflow-x:auto}svg{max-width:100%;height:auto}\n")
         .append(".route{font-size:12px}h2{border-bottom:2px solid #333;margin-top:32px}\n")
         .append("@media print{*{-webkit-print-color-adjust:exact;print-color-adjust:exact}h2,h3{break-after:avoid}svg,tr{break-inside:avoid}.scroll{overflow:visible}}\n")
         .append("</style></head><body>\n");

        h.append("<h1>CCDSALG/GDDASGO MCO2: Slay the Spire Map Traversal</h1>\n");
        members(h, d);
        setup(h, d);
        mapSection(h, d);
        representations(h, d);
        algorithms(h);
        routes(h, d);
        runtimes(h, d);
        bonus(h, d);
        return h.append("</body></html>\n").toString();
    }

    private static void members(StringBuilder h, Data d) {
        h.append("<h2>1. Group members and contributions</h2>\n")
         .append("<table><tr><th>Name</th><th>Section</th><th>Contribution</th></tr>\n");
        for (Members.Member m : d.members()) {
            row(h, "td", escape(m.name()), escape(m.section()), escape(m.contribution()));
        }
        if (d.members().isEmpty()) {
            row(h, "td", "[fill in members.csv]", "", "");
        }
        h.append("</table>\n");
    }

    private static void setup(StringBuilder h, Data d) {
        Config c = d.config();
        h.append("<h2>2. Map generation</h2>\n<p>Seed <b>").append(d.seed())
         .append("</b> (rerun with <code>--seed ").append(d.seed())
         .append("</code> and the same settings to rebuild this map). ")
         .append(d.map().size()).append(" nodes, ").append(d.map().edgeCount())
         .append(" edges, ").append(d.map().countRoutes())
         .append(" different bottom-to-top routes.</p>\n")
         .append("<p><b>Method.</b> (1) Each row gets a random number of columns, chosen only from ")
         .append("columns within reach of the row below. (2) Neighbouring rows are joined by a random ")
         .append("walk over (lower, upper) node pairs whose indices never decrease, so edges cannot ")
         .append("cross and no node is left unconnected. A row that cannot be joined is drawn again. ")
         .append("(3) Types are drawn bottom-up with weights ").append(weightText(c))
         .append("; a type that would break a rule is removed before the draw, and the others keep ")
         .append("their proportions. Because of the forced first and last rows and the no-repeat rule, ")
         .append("the share of each type on a whole map differs from these base weights.</p>\n")
         .append("<table><tr><th>Rule checked on this map</th><th>Result</th></tr>\n");
        for (Map.Entry<String, List<String>> e : MapValidator.check(d.map(), c).entrySet()) {
            row(h, "td", escape(e.getKey()),
                    e.getValue().isEmpty() ? "PASS" : "FAIL: " + escape(e.getValue().toString()));
        }
        h.append("</table>\n");
    }

    private static String weightText(Config c) {
        StringBuilder s = new StringBuilder();
        c.spawnWeights.forEach((type, w) ->
                s.append(s.length() == 0 ? "" : ", ").append(type.label).append(' ').append(w));
        return s.toString();
    }

    private static void mapSection(StringBuilder h, Data d) {
        SpireMap map = d.map();
        h.append("<h2>3. Map and node positions (Requirement 2)</h2>\n<div class=\"scroll\">")
         .append(SvgRenderer.render(map)).append("</div>\n")
         .append("<p>Small numbers are node ids.</p>\n<div class=\"scroll\"><table><tr><th>Floor</th>");
        for (int c = 0; c < map.cols(); c++) {
            h.append("<th>C").append(c + 1).append("</th>");
        }
        h.append("</tr>\n");
        for (int r = map.rows() - 1; r >= 0; r--) {
            h.append("<tr><th>F").append(r + 1).append("</th>");
            for (int c = 0; c < map.cols(); c++) {
                Node n = map.at(r, c);
                if (n == null) {
                    h.append("<td></td>");
                } else {
                    h.append("<td style=\"background:").append(n.type().color).append("\">")
                     .append(n.type().label).append(" (n").append(n.id()).append(")</td>");
                }
            }
            h.append("</tr>\n");
        }
        h.append("</table></div>\n");
    }

    private static void representations(StringBuilder h, Data d) {
        SpireMap map = d.map();
        h.append("<h2>4. Adjacency list and matrix (Requirement 1)</h2>\n<h3>Adjacency list</h3>\n<pre>")
         .append(escape(TextRenderer.adjacencyList(map))).append("</pre>\n")
         .append("<h3>Adjacency matrix</h3>\n<p>Row = source node, column = destination node. ")
         .append("1 means a directed edge exists. The matrix is not symmetric because edges only go up.</p>\n")
         .append("<div class=\"scroll\"><table class=\"matrix\" style=\"width:")
         .append((map.size() + 1) * 12).append("px\"><tr><th></th>");
        for (int v = 0; v < map.size(); v++) {
            h.append("<th>").append(v).append("</th>");
        }
        h.append("</tr>\n");
        int[][] matrix = map.adjacencyMatrix();
        for (int u = 0; u < map.size(); u++) {
            h.append("<tr><th>").append(u).append("</th>");
            for (int v = 0; v < map.size(); v++) {
                h.append(matrix[u][v] == 1 ? "<td class=\"one\">1</td>" : "<td>0</td>");
            }
            h.append("</tr>\n");
        }
        h.append("</table></div>\n");
    }

    private static void algorithms(StringBuilder h) {
        h.append("<h2>5. Search algorithms (Requirement 3)</h2>\n")
         .append("<p>Each node is worth 1 if it has the target type and 0 otherwise. A route starts at any ")
         .append("bottom-row node, ends at any top-row node, and its score is the sum of its node values. ")
         .append("A most objective maximises that score; a fewest or safest objective minimises it.</p>\n")
         .append("<table><tr><th></th><th>Depth-first search</th><th>Breadth-first search</th></tr>\n");
        row(h, "td", "Order", "Follows one branch to the top, then backtracks", "Finishes a floor before the next one");
        row(h, "td", "Value stored per node", "Best score from the node up to the top", "Best score from the bottom up to the node");
        row(h, "td", "Data structure", "Recursion (call stack)", "FIFO queue");
        row(h, "td", "Why optimal", "A node is final after all its children are final",
                "A node leaves the queue after all its parents have updated it");
        row(h, "td", "Time, list / matrix", "O(V + E) / O(V<sup>2</sup>)", "O(V + E) / O(V<sup>2</sup>)");
        h.append("</table>\n")
         .append("<p>Listing every route one by one would also work, but the number of routes can grow ")
         .append("exponentially with the number of floors. Storing one best value per node avoids that.</p>\n");
    }

    private static void routes(StringBuilder h, Data d) {
        h.append("<h2>6. Routes generated</h2>\n<table><tr><th>Objective</th><th>DFS score</th><th>BFS score</th><th>Same route?</th></tr>\n");
        for (Objective o : d.objectives()) {
            Route a = d.dfs().get(o);
            Route b = d.bfs().get(o);
            row(h, "td", escape(o.name()), String.valueOf(a.score()), String.valueOf(b.score()),
                    a.path().equals(b.path()) ? "Yes" : "No");
        }
        h.append("</table>\n<p>Both searches are exact, so their scores match. When several routes tie, ")
         .append("each search may report a different one. In the pictures, DFS is the thick solid blue ")
         .append("line and BFS is the dashed orange line.</p>\n");
        for (Objective o : d.objectives()) {
            Route a = d.dfs().get(o);
            Route b = d.bfs().get(o);
            h.append("<h3>").append(escape(o.name())).append(": ").append(a.score()).append(' ')
             .append(o.target().label.toLowerCase()).append(" node(s)</h3>\n")
             .append("<p class=\"route\"><b>DFS:</b> ").append(escape(TextRenderer.path(d.map(), a.path())))
             .append("</p>\n<p class=\"route\"><b>BFS:</b> ")
             .append(escape(TextRenderer.path(d.map(), b.path()))).append("</p>\n<div class=\"scroll\">")
             .append(SvgRenderer.render(d.map(), a.path(), b.path(), null)).append("</div>\n");
        }
    }

    private static void runtimes(StringBuilder h, Data d) {
        h.append("<h2>7. Comparative runtimes</h2>\n");
        if (d.times() == null) {
            h.append("<p>Benchmark skipped (run without <code>--no-bench</code>).</p>\n");
            return;
        }
        h.append("<p>Median time of one search in microseconds, over 31 batches of 1,000 runs after a ")
         .append("warm-up. Java ").append(System.getProperty("java.version")).append(", ")
         .append(System.getProperty("os.name")).append(", ").append(System.getProperty("os.arch"))
         .append(". Graph construction and printing are not timed.</p>\n<table><tr><th>Objective</th>");
        for (String v : Benchmark.VARIANTS) {
            h.append("<th>").append(v).append("</th>");
        }
        h.append("</tr>\n");
        for (Objective o : d.objectives()) {
            h.append("<tr><td>").append(escape(o.name())).append("</td>");
            for (String v : Benchmark.VARIANTS) {
                h.append(String.format(Locale.US, "<td>%.3f</td>", d.times().get(o).get(v)));
            }
            h.append("</tr>\n");
        }
        h.append("</table>\n<table><tr><th>Objective</th><th>Nodes expanded (DFS / BFS)</th>")
         .append("<th>Edges examined (DFS / BFS)</th></tr>\n");
        for (Objective o : d.objectives()) {
            Route a = d.dfs().get(o);
            Route b = d.bfs().get(o);
            row(h, "td", escape(o.name()), a.nodesExpanded() + " / " + b.nodesExpanded(),
                    a.edgesExamined() + " / " + b.edgesExamined());
        }
        h.append("</table>\n<h3>Observations</h3>\n<ul>\n");
        double dfsList = average(d, "DFS (list)");
        double bfsList = average(d, "BFS (list)");
        double dfsMatrix = average(d, "DFS (matrix)");
        double bfsMatrix = average(d, "BFS (matrix)");
        h.append(String.format(Locale.US,
                "<li>On the adjacency list, %s was faster on average (DFS %.3f, BFS %.3f microseconds).</li>\n",
                dfsList < bfsList ? "DFS" : "BFS", dfsList, bfsList));
        h.append(String.format(Locale.US,
                "<li>Average matrix time divided by list time: DFS %.2f, BFS %.2f. For every node below "
                + "the top, a matrix search scans a whole row of %d cells (%d cells in total), while a "
                + "list search reads only the %d edges.</li>\n",
                dfsMatrix / dfsList, bfsMatrix / bfsList, d.map().size(),
                (d.map().size() - d.map().row(d.map().rows() - 1).size()) * d.map().size(),
                d.map().edgeCount()));
        h.append(String.format(Locale.US,
                "<li>On the adjacency matrix, %s was faster on average (DFS %.3f, BFS %.3f microseconds).</li>\n",
                dfsMatrix < bfsMatrix ? "DFS" : "BFS", dfsMatrix, bfsMatrix));
        h.append("<li>DFS and BFS have the same complexity here and explore the same graph, so the ")
         .append("differences between them are likely due to constant costs, such as recursion ")
         .append("compared with queue operations.</li>\n")
         .append("<li>All objectives search the same graph, so their times should be similar. ")
         .append("Timings vary a little from run to run and between computers.</li>\n</ul>\n");
    }

    private static double average(Data d, String variant) {
        return d.times().values().stream().mapToDouble(m -> m.get(variant)).average().orElse(0);
    }

    private static void bonus(StringBuilder h, Data d) {
        h.append("<h2>8. Bonus: weighted shortest route</h2>\n")
         .append("<p><b>Interpretation:</b> ").append(d.budget())
         .append(" is the cost budget of the route to the end. The weights ")
         .append(d.weights().isSpecification() ? "follow the specification's table, plus "
                 : "were changed from the specification's table for this run, plus ").append(d.weights().longEdgePenalty)
         .append(" for an edge spanning 2 columns. Mystery to Mystery is not in the table; we assume ")
         .append(d.weights().base(NodeType.MYSTERY, NodeType.MYSTERY))
         .append(". The route is found with Dijkstra's algorithm, because DFS and BFS do not account ")
         .append("for weights by themselves.</p>\n");
        h.append("<h3>Cheapest route on the map above</h3>\n");
        cheapest(h, d.map(), d.cheapest(), d.weights(), d.budget());
        if (d.dijkstraTime() != null) {
            h.append(String.format(Locale.US, "<p>Median Dijkstra time: %.3f microseconds.</p>\n",
                    d.dijkstraTime()));
        }
        h.append("<h3>A map whose cheapest route costs exactly ").append(d.budget()).append("</h3>\n");
        if (d.bonusMap() == null) {
            h.append("<p>No such map was found within the search limit.</p>\n");
            return;
        }
        BudgetSearch.Result b = d.bonusMap();
        h.append("<p>Random maps were generated until one matched: seed <b>").append(b.seed())
         .append("</b>, found after ").append(b.attempts()).append(" map(s). All map rules still apply.</p>\n");
        cheapest(h, b.map(), b.route(), d.weights(), d.budget());
    }

    private static void cheapest(StringBuilder h, SpireMap map, Route route, EdgeWeights w, int budget) {
        h.append("<p>Cost <b>").append(route.score()).append("</b> (")
         .append(route.score() <= budget ? "within" : "over").append(" the budget of ").append(budget)
         .append(").</p>\n<p class=\"route\">")
         .append(escape(TextRenderer.weightedPath(map, route.path(), w)))
         .append("</p>\n<div class=\"scroll\">")
         .append(SvgRenderer.render(map, route.path(), null, w)).append("</div>\n");
    }

    private static void row(StringBuilder h, String tag, String... cells) {
        h.append("<tr>");
        for (String cell : cells) {
            h.append('<').append(tag).append('>').append(cell).append("</").append(tag).append('>');
        }
        h.append("</tr>\n");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
