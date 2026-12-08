package ara325;

/**
 * Soluções exatas usadas para validar os esquemas numéricos.
 *
 * <ul>
 *   <li>Calor 1D: u(x, 0) = sin(πx), α = 1, L = 1, Dirichlet 0 →
 *       u(x, t) = sin(πx)·exp(−π²t).</li>
 *   <li>Onda 1D: u(x, 0) = sin(πx), u_t(x, 0) = 0, c = 1 →
 *       u(x, t) = sin(πx)·cos(πt).</li>
 *   <li>Laplace: quadrado unitário, topo u = sin(πx), demais bordas 0 →
 *       u(x, y) = sin(πx)·sinh(πy)/sinh(π).</li>
 * </ul>
 */
public final class Exact {

    private Exact() {
    }

    /** Calor 1D exato para a condição inicial senoidal. */
    public static double heatSine(double x, double t) {
        return Math.sin(Math.PI * x) * Math.exp(-Math.PI * Math.PI * t);
    }

    /** Onda 1D exata para a condição inicial senoidal (c = 1). */
    public static double waveSine(double x, double t) {
        return Math.sin(Math.PI * x) * Math.cos(Math.PI * t);
    }

    /** Laplace exato no quadrado unitário, topo sin(πx). */
    public static double laplace(double x, double y) {
        return Math.sin(Math.PI * x) * Math.sinh(Math.PI * y) / Math.sinh(Math.PI);
    }

    /** Laplace exato no centro (0.5, 0.5): sinh(π/2)/sinh(π) ≈ 0.1993. */
    public static double laplaceCenter() {
        return laplace(0.5, 0.5);
    }
}
