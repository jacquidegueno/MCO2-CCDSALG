# CCDSALG/GDDASGO MCO2: Slay the Spire Map Traversal

## Group

| Name | Section |
| --------------------------| ---- |
| De Gueno, Jacqui Danielle | S40B |
| Demiar, Chezka Nicole     | S40B |
| Geronimo, Patrick         | S40B |

## Description

A Java program that generates a random 8-column by 12-floor map, stores it as an adjacency list and
an adjacency matrix, and uses depth-first and breadth-first search to find:

- the route with the most treasure nodes
- the route with the most mystery nodes
- the safest route (fewest enemies)
- the most dangerous route (most enemies)

Bonus: weighted edges and the cheapest route (Dijkstra), with a cost budget of 18.

## Requirements

JDK 17 or newer. No external libraries.

## How to run

| Task | Windows | macOS / Linux |
| --- | --- | --- |
| Run (new random map) | `run.bat` | `./run.sh` |
| Rebuild a particular map | `run.bat --seed 2026` | `./run.sh --seed 2026` |
| Run the tests | `test.bat` | `./test.sh` |
| List all options | `run.bat --help` | `./run.sh --help` |

In Windows PowerShell, type `.\run.bat`, and put quotes around values that contain commas,
for example `.\run.bat --prob "30,30,20,15,5"`.

Manual compile (any system, from the project folder):

```
javac -encoding UTF-8 -d out src/spire/*.java
java -cp out spire.Main
```

In an IDE, mark `src` as the source folder, run `spire.Main`, and use the project folder as the
working directory.

## Expected output

The console shows, in order:

1. the node-position table and the result of the rule check
2. the adjacency list and adjacency matrix
3. the DFS and BFS route for each objective, with its score
4. the median running time of each search on both graph representations (takes a few seconds)
5. the bonus cheapest route, plus the seed of a map whose cheapest route costs exactly 18

It also creates the `output` folder:

| File | Content |
| --- | --- |
| `report.html` | Results document with map pictures, tables, routes and runtimes (Print, then Save as PDF) |
| `map.svg` | Picture of the map |
| `node_table.txt` | Node type at each position |
| `adjacency_list.txt` | Adjacency list |
| `adjacency_matrix.csv` | Adjacency matrix |
| `weighted_adjacency_list.txt` | Adjacency list with bonus edge weights |

Positions are written `F<floor>-C<column>`; F1 is the bottom floor. `n12` is the node with id 12.
Symbols: `E` Enemy, `?` Mystery, `T` Treasure, `R` Rest, `M` Merchant.

## Options

| Option | Meaning (default) |
| --- | --- |
| `--seed N` | Rebuild a particular map (random) |
| `--rows N`, `--cols N` | Map size (12, 8) |
| `--span N` | Maximum column distance of an edge (2) |
| `--ends MIN-MAX` | Node count of first and last rows (3-5) |
| `--prob E,Y,T,R,M` | Spawn weights (40,25,15,15,5) |
| `--no-repeat A,B` | Types that cannot follow themselves (rest,treasure,merchant) |
| `--objective max:TYPE` | Add a route objective, `max` or `min` |
| `--weight FROM:TO=N` | Change one bonus weight, in one direction |
| `--long-penalty N` | Extra weight for a 2-column edge (1) |
| `--budget N` | Bonus cost target (18) |
| `--exact-cost` | Use a map whose cheapest route equals the budget for the whole run |
| `--no-bench`, `--quiet` | Skip timing; hide list and matrix |
| `--out DIR` | Output folder (`output`) |

## How we read the specification

| Point | Our implementation |
| --- | --- |
| 8x12 grid | 8 columns, 12 floors |
| Edges | Go from one floor to the next one up |
| Intersect | Two edges between the same floors may share an end node but never cross |
| Same type consecutively | Rest, Treasure and Merchant cannot connect to a node of the same type |
| Spawn chances | Base weights; a type that would break a rule is removed and the rest keep their proportions |
| Playable map | Every node can be reached from floor 1 and can reach floor 12 |
| Route | Starts at any floor 1 node and ends at any floor 12 node |
| Bonus total of 18 | Budget for the cost of the route to the end |
| Mystery to Mystery weight | Not listed in the table; assumed 1 |
| 2-column edge | Weight + 1 |

## Source layout

| File (in `src/spire`) | Role |
| --- | --- |
| `Main` | Command line and program flow |
| `Config`, `NodeType`, `Node`, `SpireMap` | Settings and data model |
| `MapGenerator`, `MapValidator` | Builds a map; independently checks every rule |
| `Graph`, `AdjacencyListGraph`, `AdjacencyMatrixGraph` | Graph representations |
| `PathFinder`, `DepthFirstSearch`, `BreadthFirstSearch`, `Objective`, `Route` | Required searches |
| `EdgeWeights`, `Dijkstra`, `BudgetSearch` | Bonus |
| `Benchmark` | Timing |
| `TextRenderer`, `SvgRenderer`, `HtmlReport`, `Members` | Output |

`test/spire/SpireTest.java` generates thousands of maps under different settings, checks each
against the rules, and compares every DFS, BFS and Dijkstra answer with a brute force over all routes.

## Member contributions

| Name | Contribution |
| --- | --- |
| [De Gueno, Jacqui Danielle ] | [Assigned Files (src/spire/):Config.java (CLI flag parsing: --seed, --rows, --prob, etc.), NodeType.java, Node.java, SpireMap.java (Core data models), MapGenerator.java (Random map generation with crossing-edge prevention, spawn weights, and no-repeat constraints) and MapValidator.java (Independent rule verification: reachability from F1 to F12, edge validity)] |
| [Demiar, Chezka Nicole] | [Graph.java (Common interface for graph operations), AdjacencyListGraph.java & AdjacencyMatrixGraph.java (Dual representations), Objective.java & Route.java (Search goals and path tracking models), PathFinder.java, DepthFirstSearch.java, and BreadthFirstSearch.java (DFS & BFS implementations for max treasure, max mystery, min/max enemies)] |
| [Geronimo, Patrick] | [EdgeWeights.java, Dijkstra.java, BudgetSearch.java (Bonus weighted edges, 2-column penalty, exact-cost 18 budget seed finder), Benchmark.java (Median runtime calculation comparing Adjacency List vs. Matrix), TextRenderer.java, SvgRenderer.java, HtmlReport.java, Members.java (Console output, .txt/.csv exports, map.svg, and report.html), Main.java (Co-owned/integrated at the end to tie CLI flow, searches, and rendering together), test/spire/SpireTest.java (Unit tests & brute-force verification suite)] |
