package ara325;

/**
 * Calor 2D: u_t = α·∇²u pelo esquema explícito em grade N×N.
 *
 * <p>u[i][j]^(n+1) = u[i][j]^n + r·(u[i+1][j] + u[i−1][j] + u[i][j+1]
 * + u[i][j−1] − 4u[i][j]), com r = α·dt/dx². O esquema é estável
 * somente se r ≤ 1/4 — o construtor recusa valores maiores.</p>
 *
 * <p>Condição inicial: placa fria com um ponto quente no centro
 * (temperatura 1). Bordas fixas em 0 (Dirichlet). Pelo princípio do
 * máximo, a temperatura máxima decai monotonicamente.</p>
 */
public class Heat2D {

    public static final double ALPHA = 1.0;

    private final int n;
    private final double dx;
    private final double r;
    private final double[][] u;
    private double t;

    public Heat2D(int n, double r) {
        if (n < 3) {
            throw new IllegalArgumentException("n deve ser pelo menos 3.");
        }
        if (r <= 0 || r > 0.25) {
            throw new IllegalArgumentException(
                "r = " + r + " fora da faixa estável. O esquema explícito 2D "
                + "exige r = α·dt/dx² ≤ 1/4; use r ≤ 0.25 (por exemplo, --r 0.2).");
        }
        this.n = n;
        this.dx = 1.0 / (n - 1);
        this.r = r;
        this.u = new double[n][n];
        this.t = 0.0;
        u[n / 2][n / 2] = 1.0;
    }

    public double dt() {
        return r * dx * dx / ALPHA;
    }

    public void step() {
        double[][] novo = new double[n][n];
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < n - 1; j++) {
                novo[i][j] = u[i][j] + r * (u[i + 1][j] + u[i - 1][j]
                    + u[i][j + 1] + u[i][j - 1] - 4 * u[i][j]);
            }
        }
        for (int i = 0; i < n; i++) {
            System.arraycopy(novo[i], 0, u[i], 0, n);
        }
        t += dt();
    }

    public void run(int passos) {
        for (int k = 0; k < passos; k++) {
            step();
        }
    }

    public double max() {
        double m = u[0][0];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                m = Math.max(m, u[i][j]);
            }
        }
        return m;
    }

    public double centerValue() {
        return u[n / 2][n / 2];
    }

    public int getN() {
        return n;
    }

    public double getR() {
        return r;
    }

    public double getT() {
        return t;
    }

    /** Cópia da grade atual (u[i][j], i = x, j = y). */
    public double[][] getGrid() {
        double[][] copia = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(u[i], 0, copia[i], 0, n);
        }
        return copia;
    }

    /** Mapa ASCII do campo: de ' ' (frio) a '@' (quente). */
    public String asciiMap() {
        String rampa = " .:-=+*#%@";
        double m = max();
        StringBuilder sb = new StringBuilder();
        for (int j = n - 1; j >= 0; j--) {
            for (int i = 0; i < n; i++) {
                double f = m > 0 ? u[i][j] / m : 0.0;
                int k = (int) Math.round(f * (rampa.length() - 1));
                sb.append(rampa.charAt(Math.max(0, Math.min(rampa.length() - 1, k))));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
