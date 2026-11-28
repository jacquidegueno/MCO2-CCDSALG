package spire;

import java.util.List;

/** Draws the map as an SVG picture in the style of the specification's sample layout. */
public final class SvgRenderer {
    private static final int X_GAP = 74;
    private static final int Y_GAP = 62;
    private static final int LEFT = 70;
    private static final int TOP = 40;
    private static final int RADIUS = 14;
    public static final String PRIMARY = "#0d47a1";
    public static final String SECONDARY = "#e65100";

    private SvgRenderer() { }

    public static String render(SpireMap map) {
        return render(map, null, null, null);
    }

    /**
     * @param first   route drawn as a thick solid line (may be null)
     * @param second  route drawn as a dashed line on top of it (may be null)
     * @param weights when given, each edge is labelled with its weight
     */
    public static String render(SpireMap map, List<Integer> first, List<Integer> second,
                                EdgeWeights weights) {
        // Never narrower than the legend underneath.
        int width = Math.max(LEFT + (map.cols() - 1) * X_GAP + 40, 20 + 104 * NodeType.values().length + 20);
        int height = TOP + (map.rows() - 1) * Y_GAP + 75;
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(width)
           .append("\" height=\"").append(height)
           .append("\" viewBox=\"0 0 ").append(width).append(' ').append(height)
           .append("\" font-family=\"sans-serif\" font-size=\"13\">\n")
           .append("<rect width=\"100%\" height=\"100%\" fill=\"#f4f2ea\"/>\n");

        for (int r = 0; r < map.rows(); r++) {
            line(svg, LEFT - 20, y(map, r), width - 20, y(map, r), "#bbb", 1, "2,4");
            text(svg, 12, y(map, r) + 4, "start", "F" + (r + 1));
        }
        for (int c = 0; c < map.cols(); c++) {
            text(svg, x(c), height - 38, "middle", "C" + (c + 1));
        }

        for (Node from : map.nodes()) {
            for (int id : map.neighbors(from.id())) {
                edge(svg, map, from, map.node(id), "#555", 1.3, null, true);
            }
        }
        highlight(svg, map, first, PRIMARY, 6, null);
        highlight(svg, map, second, SECONDARY, 2.5, "7,5");

        if (weights != null) {
            for (Node from : map.nodes()) {
                for (int id : map.neighbors(from.id())) {
                    Node to = map.node(id);
                    // Placed a third of the way up so labels of neighbouring edges stay apart.
                    double lx = x(from.col()) + (x(to.col()) - x(from.col())) * 0.36;
                    double ly = y(map, from.row()) - Y_GAP * 0.36;
                    svg.append(String.format(java.util.Locale.US,
                            "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"7\" fill=\"#fff\" stroke=\"#999\"/>\n",
                            lx, ly));
                    svg.append(String.format(java.util.Locale.US,
                            "<text x=\"%.1f\" y=\"%.1f\" text-anchor=\"middle\" font-size=\"10\">%d</text>\n",
                            lx, ly + 3.5, weights.weight(from, to)));
                }
            }
        }

        for (Node n : map.nodes()) {
            svg.append("<circle cx=\"").append(x(n.col())).append("\" cy=\"").append(y(map, n.row()))
               .append("\" r=\"").append(RADIUS).append("\" fill=\"").append(n.type().color)
               .append("\" stroke=\"#222\" stroke-width=\"1.5\"><title>")
               .append(TextRenderer.describe(n)).append("</title></circle>\n");
            text(svg, x(n.col()), y(map, n.row()) + 5, "middle",
                    "<tspan font-weight=\"bold\">" + n.type().symbol + "</tspan>");
            svg.append("<text x=\"").append(x(n.col()) + RADIUS + 1).append("\" y=\"")
               .append(y(map, n.row()) + 15).append("\" font-size=\"9\" fill=\"#333\">")
               .append(n.id()).append("</text>\n");
        }

        int legendX = 20;
        for (NodeType t : NodeType.values()) {
            svg.append("<circle cx=\"").append(legendX).append("\" cy=\"").append(height - 16)
               .append("\" r=\"8\" fill=\"").append(t.color).append("\" stroke=\"#222\"/>\n");
            text(svg, legendX, height - 12, "middle", t.symbol);
            text(svg, legendX + 12, height - 12, "start", t.label);
            legendX += 104;
        }
        return svg.append("</svg>\n").toString();
    }

    private static int x(int col) {
        return LEFT + col * X_GAP;
    }

    private static int y(SpireMap map, int row) {
        return TOP + (map.rows() - 1 - row) * Y_GAP;
    }

    private static void highlight(StringBuilder svg, SpireMap map, List<Integer> path,
                                  String color, double width, String dash) {
        if (path == null) {
            return;
        }
        for (int i = 1; i < path.size(); i++) {
            edge(svg, map, map.node(path.get(i - 1)), map.node(path.get(i)),
                    color, width, dash, false);
        }
    }

    private static void edge(StringBuilder svg, SpireMap map, Node a, Node b, String color,
                             double width, String dash, boolean arrow) {
        double x1 = x(a.col());
        double y1 = y(map, a.row());
        double x2 = x(b.col());
        double y2 = y(map, b.row());
        line(svg, x1, y1, x2, y2, color, width, dash);
        if (arrow) {            // a small triangle just short of the target shows the direction
            double length = Math.hypot(x2 - x1, y2 - y1);
            double ux = (x2 - x1) / length;
            double uy = (y2 - y1) / length;
            double tipX = x2 - ux * (RADIUS + 1);
            double tipY = y2 - uy * (RADIUS + 1);
            double baseX = tipX - ux * 7;
            double baseY = tipY - uy * 7;
            svg.append(String.format(java.util.Locale.US,
                    "<polygon points=\"%.1f,%.1f %.1f,%.1f %.1f,%.1f\" fill=\"%s\"/>\n",
                    tipX, tipY, baseX - uy * 3.5, baseY + ux * 3.5,
                    baseX + uy * 3.5, baseY - ux * 3.5, color));
        }
    }

    private static void line(StringBuilder svg, double x1, double y1, double x2, double y2,
                             String color, double width, String dash) {
        svg.append(String.format(java.util.Locale.US,
                "<line x1=\"%.1f\" y1=\"%.1f\" x2=\"%.1f\" y2=\"%.1f\" stroke=\"%s\" stroke-width=\"%.1f\"",
                x1, y1, x2, y2, color, width));
        if (dash != null) {
            svg.append(" stroke-dasharray=\"").append(dash).append('"');
        }
        svg.append("/>\n");
    }

    private static void text(StringBuilder svg, int x, int y, String anchor, String content) {
        svg.append("<text x=\"").append(x).append("\" y=\"").append(y)
           .append("\" text-anchor=\"").append(anchor).append("\">")
           .append(content).append("</text>\n");
    }
}
