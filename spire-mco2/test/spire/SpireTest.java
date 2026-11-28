package spire;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Self-checking tests with no external libraries. Every search result is compared with a brute
 * force that lists all routes one by one, and every map is checked against the rules.
 */
public final class SpireTest {
    private static int checks;

    private SpireTest() { }

    public static void main(String[] args) {
        edgeWeightTable();
        validatorCatchesBrokenMaps();
        handMadeMap();
        randomMaps("default settings", new Config(), 5000);

        Config c = new Config();
        c.rows = 15;
        c.cols = 7;
        randomMaps("7 x 15 like the sample", c, 200);

        c = new Config();
        c.maxSpan = 1;
        randomMaps("span 1", c, 500);

        c = new Config();
        c.maxSpan = 3;
        c.rows = 9;
        randomMaps("span 3", c, 300);

        c = new Config();
        c.endRowMin = 1;
        c.endRowMax = 8;
        randomMaps("end rows 1-8", c, 500);

        c = new Config();
        c.rows = 2;
        randomMaps("2 floors", c, 500);

        c = new Config();
        c.cols = 3;
        c.endRowMax = 3;
        randomMaps("3 columns", c, 500);

        c = new Config();
        c.spawnWeights.put(NodeType.ENEMY, 0);
        randomMaps("no random enemies", c, 500);

        c = new Config();
        c.noRepeat.add(NodeType.MYSTERY);
        c.lastRowType = NodeType.TREASURE;
        randomMaps("mystery cannot repeat, treasure on top", c, 500);

        membersFile();
        sameSeedSameMap();
        spawnProportions();
        budgetSearch();
        System.out.println("ALL TESTS PASSED (" + checks + " checks)");
    }

    private static void randomMaps(String label, Config config, int count) {
        EdgeWeights weights = new EdgeWeights();
        for (int seed = 0; seed < count; seed++) {
            SpireMap map = new MapGenerator(config, new Random(seed)).generate();
            String where = label + ", seed " + seed;
            check(MapValidator.isValid(map, config),
                    where + ": " + MapValidator.check(map, config));
            List<List<Integer>> all = allRoutes(map);
            check(map.countRoutes().intValue() == all.size(), where + ": route count");
            check(!all.isEmpty(), where + ": no route");
            Graph list = new AdjacencyListGraph(map);
            Graph matrix = new AdjacencyMatrixGraph(map);
            for (NodeType type : NodeType.values()) {
                for (boolean maximize : new boolean[] {true, false}) {
                    Objective o = new Objective("test", type, maximize);
                    int expected = bruteForce(map, all, o);
                    for (PathFinder finder : List.of(new DepthFirstSearch(), new BreadthFirstSearch())) {
                        for (Graph graph : List.of(list, matrix)) {
                            Route r = finder.find(graph, map, o);
                            String tag = where + " " + finder.name() + " " + type + " " + maximize;
                            check(all.contains(r.path()), tag + ": not a real route");
                            check(r.score() == expected, tag + ": score " + r.score() + " != " + expected);
                            check(score(map, r.path(), o) == r.score(), tag + ": score differs from path");
                        }
                    }
                }
            }
            int cheapest = all.stream().mapToInt(p -> cost(map, p, weights)).min().orElseThrow();
            Route r = Dijkstra.cheapestRoute(map, weights);
            check(r.score() == cheapest, where + ": Dijkstra " + r.score() + " != " + cheapest);
            check(all.contains(r.path()) && cost(map, r.path(), weights) == r.score(),
                    where + ": Dijkstra path");
        }
        System.out.println("ok  " + label + " (" + count + " maps)");
    }

    private static List<List<Integer>> allRoutes(SpireMap map) {
        List<List<Integer>> routes = new ArrayList<>();
        for (int start : map.row(0)) {
            extend(map, new ArrayList<>(List.of(start)), routes);
        }
        return new RouteList(routes);
    }

    /** A list with a fast contains(), since large maps have thousands of routes. */
    private static final class RouteList extends java.util.AbstractList<List<Integer>> {
        private final List<List<Integer>> items;
        private final java.util.Set<List<Integer>> set;

        RouteList(List<List<Integer>> items) {
            this.items = items;
            this.set = new java.util.HashSet<>(items);
        }

        @Override
        public List<Integer> get(int i) { return items.get(i); }

        @Override
        public int size() { return items.size(); }

        @Override
        public boolean contains(Object o) { return set.contains(o); }
    }

    private static void extend(SpireMap map, List<Integer> path, List<List<Integer>> routes) {
        int u = path.get(path.size() - 1);
        if (map.isTop(u)) {
            routes.add(List.copyOf(path));
            return;
        }
        for (int v : map.neighbors(u)) {
            path.add(v);
            extend(map, path, routes);
            path.remove(path.size() - 1);
        }
    }

    private static int bruteForce(SpireMap map, List<List<Integer>> routes, Objective o) {
        int best = score(map, routes.get(0), o);
        for (List<Integer> p : routes) {
            int s = score(map, p, o);
            if (o.better(s, best)) {
                best = s;
            }
        }
        return best;
    }

    private static int score(SpireMap map, List<Integer> path, Objective o) {
        return path.stream().mapToInt(id -> o.value(map.node(id))).sum();
    }

    private static int cost(SpireMap map, List<Integer> path, EdgeWeights w) {
        int total = 0;
        for (int i = 1; i < path.size(); i++) {
            total += w.weight(map.node(path.get(i - 1)), map.node(path.get(i)));
        }
        return total;
    }

    /** Every row of the specification's weight table, written out by hand. */
    private static void edgeWeightTable() {
        NodeType e = NodeType.ENEMY;
        NodeType y = NodeType.MYSTERY;
        NodeType t = NodeType.TREASURE;
        NodeType r = NodeType.REST;
        NodeType m = NodeType.MERCHANT;
        EdgeWeights w = new EdgeWeights();
        for (NodeType any : NodeType.values()) {
            check(w.base(e, any) == 1 && w.base(any, e) == 1, "enemy weights");
        }
        Object[][] expected = {
            {t, y, 1}, {y, t, 1},
            {t, r, 2}, {t, m, 2}, {r, t, 2}, {r, y, 2}, {m, t, 2}, {m, y, 2},
            {y, r, 3}, {y, m, 3},
            {r, m, 4}, {m, r, 4},
            {y, y, 1}};
        for (Object[] row : expected) {
            check(w.base((NodeType) row[0], (NodeType) row[1]) == (int) row[2],
                    "weight " + row[0] + " -> " + row[1]);
        }
        Node from = new Node(0, 0, 3, y);
        check(w.weight(from, new Node(1, 1, 3, r)) == 3, "straight edge");
        check(w.weight(from, new Node(1, 1, 4, r)) == 3, "1-column edge");
        check(w.weight(from, new Node(1, 1, 5, r)) == 4, "2-column edge to the right");
        check(w.weight(from, new Node(1, 1, 1, r)) == 4, "2-column edge to the left");
        System.out.println("ok  edge weight table");
    }

    /** A broken map for each kind of rule, to show that the validator really detects it. */
    private static void validatorCatchesBrokenMaps() {
        Config c = new Config();
        c.rows = 3;
        c.endRowMin = 1;

        SpireMap crossing = new SpireMap(3, 8);
        int a = crossing.addNode(0, 0, NodeType.ENEMY).id();
        int b = crossing.addNode(0, 1, NodeType.ENEMY).id();
        int d = crossing.addNode(1, 0, NodeType.ENEMY).id();
        int e = crossing.addNode(1, 1, NodeType.ENEMY).id();
        int f = crossing.addNode(2, 0, NodeType.REST).id();
        crossing.addEdge(a, e);
        crossing.addEdge(b, d);
        crossing.addEdge(d, f);
        crossing.addEdge(e, f);
        expectViolation(crossing, c, "No two edges intersect");

        SpireMap wide = new SpireMap(3, 8);
        a = wide.addNode(0, 0, NodeType.ENEMY).id();
        b = wide.addNode(1, 3, NodeType.REST).id();
        d = wide.addNode(2, 3, NodeType.REST).id();
        wide.addEdge(a, b);
        wide.addEdge(b, d);
        wide.addEdge(b, d);
        expectViolation(wide, c, "Edges move at most 2 columns");
        expectViolation(wide, c, "No consecutive repeat");
        expectViolation(wide, c, "A node's outgoing edges");

        SpireMap bad = new SpireMap(3, 8);
        a = bad.addNode(0, 0, NodeType.MYSTERY).id();
        b = bad.addNode(0, 1, NodeType.ENEMY).id();
        d = bad.addNode(2, 0, NodeType.ENEMY).id();
        bad.addEdge(a, b);
        bad.addEdge(a, d);
        expectViolation(bad, c, "Edges are one-way");
        expectViolation(bad, c, "Every other row");
        expectViolation(bad, c, "First row is all");
        expectViolation(bad, c, "Last row is all");
        expectViolation(bad, c, "Every node is reachable");
        expectViolation(bad, new Config(), "First and last rows");
        expectViolation(bad, new Config(), "Grid is");
        System.out.println("ok  validator detects every kind of violation");
    }

    private static void expectViolation(SpireMap map, Config c, String rulePrefix) {
        boolean found = MapValidator.check(map, c).entrySet().stream()
                .anyMatch(x -> x.getKey().startsWith(rulePrefix) && !x.getValue().isEmpty());
        check(found, "validator missed: " + rulePrefix);
    }

    /** A tiny map whose answers can be worked out on paper. */
    private static void handMadeMap() {
        //   F3:  R(4)
        //        |   \
        //   F2:  T(2)  E(3)
        //        |   /
        //   F1:  E(0)  and E(1) -> E(3)
        SpireMap map = new SpireMap(3, 8);
        map.addNode(0, 0, NodeType.ENEMY);
        map.addNode(0, 1, NodeType.ENEMY);
        map.addNode(1, 0, NodeType.TREASURE);
        map.addNode(1, 1, NodeType.ENEMY);
        map.addNode(2, 0, NodeType.REST);
        map.addEdge(0, 2);
        map.addEdge(1, 3);
        map.addEdge(2, 4);
        map.addEdge(3, 4);
        Graph g = new AdjacencyListGraph(map);
        for (PathFinder f : List.of(new DepthFirstSearch(), new BreadthFirstSearch())) {
            check(f.find(g, map, Objective.REQUIRED.get(0)).path().equals(List.of(0, 2, 4)), "treasure");
            check(f.find(g, map, Objective.REQUIRED.get(1)).score() == 0, "mystery");
            check(f.find(g, map, Objective.REQUIRED.get(2)).path().equals(List.of(0, 2, 4)), "safest");
            check(f.find(g, map, Objective.REQUIRED.get(3)).path().equals(List.of(1, 3, 4)), "dangerous");
        }
        // 0 -> 2 -> 4 costs 1 + 2; 1 -> 3 -> 4 costs 1 + 1.
        check(Dijkstra.cheapestRoute(map, new EdgeWeights()).score() == 2, "cheapest");
        System.out.println("ok  hand-made map");
    }

    private static void membersFile() {
        check(Members.split("Ana Cruz,S11,Search, tests").equals(
                List.of("Ana Cruz", "S11", "Search, tests")), "plain line");
        check(Members.split("\"Cruz, Ana\",S11,\"Search, tests\"").equals(
                List.of("Cruz, Ana", "S11", "Search, tests")), "quoted line");
        check(Members.split("Ana").equals(List.of("Ana", "", "")), "name only");
        System.out.println("ok  members.csv parsing");
    }

    private static void sameSeedSameMap() {
        SpireMap a = new MapGenerator(new Config(), new Random(42)).generate();
        SpireMap b = new MapGenerator(new Config(), new Random(42)).generate();
        check(a.nodes().equals(b.nodes()), "same nodes");
        check(TextRenderer.adjacencyList(a).equals(TextRenderer.adjacencyList(b)), "same edges");
        System.out.println("ok  a seed always rebuilds the same map");
    }

    /** Where no rule removes a type, the observed shares should match 40/25/15/15/5. */
    private static void spawnProportions() {
        Config c = new Config();
        c.noRepeat.clear();
        int[] count = new int[NodeType.values().length];
        int total = 0;
        for (int seed = 0; seed < 20000; seed++) {
            for (Node n : new MapGenerator(c, new Random(seed)).generate().nodes()) {
                if (n.row() > 0 && n.row() < c.rows - 1) {
                    count[n.type().ordinal()]++;
                    total++;
                }
            }
        }
        StringBuilder shares = new StringBuilder();
        for (NodeType t : NodeType.values()) {
            double share = 100.0 * count[t.ordinal()] / total;
            shares.append(String.format(" %s %.2f%%", t.label, share));
            check(Math.abs(share - t.defaultWeight) < 0.5, "share of " + t + " = " + share);
        }
        System.out.println("ok  unrestricted spawn shares:" + shares);
    }

    private static void budgetSearch() {
        BudgetSearch.Result r = BudgetSearch.find(new Config(), new EdgeWeights(), 18, 1, 200_000, 60_000);
        check(r != null, "a cost-18 map exists");
        check(r.route().score() == 18, "cost is 18");
        check(MapValidator.isValid(r.map(), new Config()), "bonus map is legal");
        SpireMap rebuilt = new MapGenerator(new Config(), new Random(r.seed())).generate();
        check(Dijkstra.cheapestRoute(rebuilt, new EdgeWeights()).score() == 18, "seed rebuilds it");
        System.out.println("ok  budget-18 map (seed " + r.seed() + ", " + r.attempts() + " attempts)");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
