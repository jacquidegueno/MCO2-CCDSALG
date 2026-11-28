# Presentation study guide (for the group; not part of the submission)

## Three-day plan

| Day | Everyone does |
| --- | --- |
| 1 | Run the program and tests. Read `Config`, `SpireMap`, `MapGenerator`. Email the professor the questions below. |
| 2 | Read the two searches and the bonus. Trace DFS and BFS by hand on a 3-floor map. Push to GitHub. Fill in names and contributions. |
| 3 | Generate the final report on one computer, rewrite the observations in your own words, rehearse the changes below. |

Each of you should be able to explain all of it, because any member may be asked.

## Ask the professor

1. Is the grid 8 columns by 12 floors?
2. "Total map cost of 18": a budget for the shortest route (our reading), an exact route cost
   (`--exact-cost`), or the sum of all edge weights?
3. What is the weight of Mystery to Mystery?
4. Does "consecutive" mean connected by an edge (our reading), or also side by side on a floor?
5. Must DFS and BFS be the plain textbook versions, or may they store best scores (ours do)?

## One-minute explanations

**Map generation.** Pick columns for a floor, only among columns the floor below can reach. Walk
two pointers (one per floor) from left to right; each step advances one or both and adds an edge.
Pointers never move back, so edges cannot cross; none is skipped, so no node is isolated. A
backward table (`finishable`) tells the walk which steps can still reach the end within the column
limit. Types are then drawn bottom-up, excluding illegal ones.

**DFS.** `best(u) = value(u) + best over children`. Computed while returning from recursion. Each
node is solved once and reused.

**BFS.** All floor 1 nodes start in the queue. Floors come out in order, so a node's score is final
when it is removed. A child keeps the better of its old and new score and remembers that parent.

**Why not stop at the first visit?** Plain BFS finds the path with the fewest edges. Here every
route has the same number of edges, and we care about node types, so a later parent can be better.

**Why not greedy?** Taking the best next node can lead into a branch with nothing good higher up.

**Complexity.** V nodes, E edges. List: O(V + E). Matrix: O(V^2). Dijkstra: O((V + E) log V).

**Why Dijkstra for the bonus?** DFS and BFS ignore weights. Dijkstra always expands the cheapest
unfinished node, which is correct because no weight is negative. The first top node removed from
the heap is the answer.

**Why does the matrix take longer?** Finding neighbours means scanning a whole row, even though a
node has only a few edges.

**Why are there fewer than 15% Rest and Treasure nodes sometimes?** The no-repeat rule removes them
in some positions. With the rule switched off, the test measures 40/25/15/15/5.

## Practise these changes

Try each one before the presentation. No code editing is needed for the first group.

| Request | Command |
| --- | --- |
| Most merchants / fewest rests | `--objective max:merchant`, `--objective min:rest` |
| Bigger map | `--rows 15 --cols 7` |
| Edges span 1 or 3 columns | `--span 1`, `--span 3` |
| First/last row 2 to 6 nodes | `--ends 2-6` |
| New probabilities | `--prob "30,30,20,15,5"` |
| Mystery cannot repeat either | `--no-repeat "rest,treasure,merchant,mystery"` |
| Change a weight (both directions need two flags) | `--weight rest:merchant=6 --weight merchant:rest=6` |
| Different budget | `--budget 15 --exact-cost` |

Large maps (30 or more columns) may report no bonus map, because the search stops after
10 seconds.

Likely code edits (practise finding the line):

| Request | Where |
| --- | --- |
| A new scoring rule, e.g. treasure counts 2 and mystery 1 | add a case in `Objective.value` that applies only to the new objective, so the four required ones do not change |
| First floor or top floor type | `Config.firstRowType`, `Config.lastRowType` |
| Default probabilities | `NodeType` |
| Weight table | `EdgeWeights` constructor |
| Route must start at a chosen node | the `map.row(0)` loops in both searches |
| Route must avoid a type | skip that neighbour in `forEachNeighbor` callbacks; handle "no route" |

## Common questions

- *Is it a DAG?* Yes. Edges only go up, so there are no cycles.
- *What does the adjacency matrix look like?* Mostly zeros, and nothing on or below the diagonal,
  because ids increase from bottom to top.
- *Do DFS and BFS always agree?* On the score, yes. On the route, not when several routes tie.
- *How do you know the answers are right?* The test lists every route and compares.
- *How were runtimes measured?* Warm-up, then the median of 31 batches of 1,000 runs, alternating
  the algorithms, because one run is too short to time and Java speeds up as it runs.
- *What is the seed for?* The same seed and settings rebuild the same map.
