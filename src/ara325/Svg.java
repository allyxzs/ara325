package ara325;

/** Geração de SVG: perfis 1D (polyline) e mapas de calor 2D (rect). */
public final class Svg {

    private static final int W = 480;
    private static final int H = 320;

    private Svg() {
    }

    /** Mapa de cores: azul (frio) → ciano → amarelo → laranja → vermelho (quente). */
    public static String colorMap(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        int[][] stops = {
            {31, 58, 147},   // azul escuro
            {46, 134, 193},  // azul claro
            {241, 196, 15},  // amarelo
            {230, 126, 34},  // laranja
            {192, 57, 43}    // vermelho
        };
        double pos = t * (stops.length - 1);
        int k = Math.min(stops.length - 2, (int) Math.floor(pos));
        double f = pos - k;
        int r = (int) Math.round(stops[k][0] + f * (stops[k + 1][0] - stops[k][0]));
        int g = (int) Math.round(stops[k][1] + f * (stops[k + 1][1] - stops[k][1]));
        int b = (int) Math.round(stops[k][2] + f * (stops[k + 1][2] - stops[k][2]));
        return String.format("#%02x%02x%02x", r, g, b);
    }

    private static String header(String titulo) {
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"" + W + "\" height=\"" + H
            + "\" viewBox=\"0 0 " + W + " " + H + "\">"
            + "<rect width=\"" + W + "\" height=\"" + H + "\" fill=\"#ffffff\"/>"
            + "<text x=\"" + (W / 2) + "\" y=\"22\" font-family=\"sans-serif\" font-size=\"15\" "
            + "text-anchor=\"middle\" fill=\"#222222\">" + titulo + "</text>";
    }

    /** Perfil 1D (temperatura ou deslocamento) como polyline. */
    public static String profile(double[] x, double[] u, String titulo) {
        double min = u[0], max = u[0];
        for (double v : u) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max - min < 1e-12) {
            max = min + 1.0;
        }
        int left = 45, right = 15, top = 35, bottom = 35;
        double x0 = 0.0, x1 = 1.0;
        StringBuilder sb = new StringBuilder();
        sb.append(header(titulo));
        sb.append("<line x1=\"").append(left).append("\" y1=\"").append(H - bottom)
            .append("\" x2=\"").append(W - right).append("\" y2=\"").append(H - bottom)
            .append("\" stroke=\"#888888\"/>");
        sb.append("<line x1=\"").append(left).append("\" y1=\"").append(top)
            .append("\" x2=\"").append(left).append("\" y2=\"").append(H - bottom)
            .append("\" stroke=\"#888888\"/>");
        sb.append("<polyline fill=\"none\" stroke=\"#c0392b\" stroke-width=\"2\" points=\"");
        for (int i = 0; i < x.length; i++) {
            double px = left + (x[i] - x0) / (x1 - x0) * (W - left - right);
            double py = (H - bottom) - (u[i] - min) / (max - min) * (H - top - bottom);
            sb.append(String.format(java.util.Locale.US, "%.1f,%.1f ", px, py));
        }
        sb.append("\"/>");
        sb.append("<text x=\"").append(left).append("\" y=\"").append(H - 10)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">x = 0</text>");
        sb.append("<text x=\"").append(W - right - 30).append("\" y=\"").append(H - 10)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">x = 1</text>");
        sb.append("<text x=\"").append(left + 2).append("\" y=\"").append(top - 4)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">máx ")
            .append(String.format(java.util.Locale.US, "%.3f", max)).append("</text>");
        sb.append("<text x=\"").append(left + 2).append("\" y=\"").append(H - bottom + 14)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">mín ")
            .append(String.format(java.util.Locale.US, "%.3f", min)).append("</text>");
        sb.append("</svg>");
        return sb.toString();
    }

    /** Mapa de calor 2D: um retângulo por célula da grade. */
    public static String heatmap(double[][] grid, String titulo) {
        int n = grid.length;
        double min = grid[0][0], max = grid[0][0];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                min = Math.min(min, grid[i][j]);
                max = Math.max(max, grid[i][j]);
            }
        }
        if (max - min < 1e-12) {
            max = min + 1.0;
        }
        int left = 10, right = 10, top = 35, bottom = 10;
        double cw = (double) (W - left - right) / n;
        double ch = (double) (H - top - bottom) / n;
        StringBuilder sb = new StringBuilder();
        sb.append(header(titulo));
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                // j = 0 é y = 0 (embaixo); no SVG o y cresce para baixo.
                double px = left + i * cw;
                double py = top + (n - 1 - j) * ch;
                double f = (grid[i][j] - min) / (max - min);
                sb.append("<rect x=\"").append(String.format(java.util.Locale.US, "%.2f", px))
                    .append("\" y=\"").append(String.format(java.util.Locale.US, "%.2f", py))
                    .append("\" width=\"").append(String.format(java.util.Locale.US, "%.2f", cw + 0.5))
                    .append("\" height=\"").append(String.format(java.util.Locale.US, "%.2f", ch + 0.5))
                    .append("\" fill=\"").append(colorMap(f)).append("\"/>");
            }
        }
        sb.append("<text x=\"").append(left).append("\" y=\"").append(H - 2)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">mín ")
            .append(String.format(java.util.Locale.US, "%.3f", min)).append("</text>");
        sb.append("<text x=\"").append(W - 110).append("\" y=\"").append(H - 2)
            .append("\" font-family=\"sans-serif\" font-size=\"11\" fill=\"#555555\">máx ")
            .append(String.format(java.util.Locale.US, "%.3f", max)).append("</text>");
        sb.append("</svg>");
        return sb.toString();
    }
}
