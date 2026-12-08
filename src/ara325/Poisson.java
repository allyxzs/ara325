package ara325;

/**
 * Poisson 2D: ∇²u = −s no quadrado unitário, resolvido por SOR.
 *
 * <p>A fonte s é positiva no centro (carga pontual ou gaussiana) e
 * zero no resto, de modo que o campo u tem um pico positivo no
 * centro da fonte. A atualização é u[i][j] = média dos vizinhos +
 * dx²·s[i][j]/4. Bordas fixas em 0.</p>
 *
 * <p>O critério de parada é o resíduo máximo — o maior desvio de
 * u[i][j] em relação a (média dos vizinhos + dx²·s/4) — menor que tol.</p>
 */
public class Poisson {

    private final int n;
    private final double dx;
    private final String fonte;
    private final double tol;
    private final int maxIter;
    private final double[][] u;
    private final double[][] s;
    private int iterations;
    private double residual;

    public Poisson(int n, String fonte, double tol, int maxIter) {
        if (n < 3) {
            throw new IllegalArgumentException("n deve ser pelo menos 3.");
        }
        if (!"centro".equals(fonte) && !"gaussiana".equals(fonte)) {
            throw new IllegalArgumentException(
                "Fonte desconhecida: " + fonte + ". Use centro ou gaussiana.");
        }
        if (tol <= 0) {
            throw new IllegalArgumentException("tol deve ser positiva.");
        }
        if (maxIter < 1) {
            throw new IllegalArgumentException("maxiter deve ser pelo menos 1.");
        }
        this.n = n;
        this.dx = 1.0 / (n - 1);
        this.fonte = fonte;
        this.tol = tol;
        this.maxIter = maxIter;
        this.u = new double[n][n];
        this.s = new double[n][n];
        this.iterations = 0;
        this.residual = Double.MAX_VALUE;
        initFonte();
    }

    private void initFonte() {
        if ("centro".equals(fonte)) {
            s[n / 2][n / 2] = 1.0;
        } else {
            double sigma = 0.1;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    double x = i * dx - 0.5;
                    double y = j * dx - 0.5;
                    s[i][j] = Math.exp(-(x * x + y * y) / (2 * sigma * sigma));
                }
            }
        }
    }

    private double avg(int i, int j) {
        return (u[i - 1][j] + u[i + 1][j] + u[i][j - 1] + u[i][j + 1]) / 4.0;
    }

    public double computeResidual() {
        double m = 0.0;
        double h2 = dx * dx;
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < n - 1; j++) {
                double esperado = avg(i, j) + h2 * s[i][j] / 4.0;
                m = Math.max(m, Math.abs(u[i][j] - esperado));
            }
        }
        return m;
    }

    /** Itera por SOR até o resíduo ficar menor que tol (ou esgotar maxiter). */
    public int solve() {
        double omega = Laplace.optimalOmega(n);
        double h2 = dx * dx;
        for (int k = 0; k < maxIter; k++) {
            for (int i = 1; i < n - 1; i++) {
                for (int j = 1; j < n - 1; j++) {
                    double alvo = avg(i, j) + h2 * s[i][j] / 4.0;
                    u[i][j] += omega * (alvo - u[i][j]);
                }
            }
            iterations = k + 1;
            residual = computeResidual();
            if (residual < tol) {
                break;
            }
        }
        return iterations;
    }

    /** Maior valor do campo (o pico da fonte). */
    public double maxValue() {
        double m = u[0][0];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                m = Math.max(m, u[i][j]);
            }
        }
        return m;
    }

    /** Posição [i, j] do máximo. */
    public int[] maxLocation() {
        int bi = 0, bj = 0;
        double m = u[0][0];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (u[i][j] > m) {
                    m = u[i][j];
                    bi = i;
                    bj = j;
                }
            }
        }
        return new int[]{bi, bj};
    }

    public int getN() {
        return n;
    }

    public String getFonte() {
        return fonte;
    }

    public int getIterations() {
        return iterations;
    }

    public double getResidual() {
        return residual;
    }

    public double[][] getGrid() {
        double[][] copia = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(u[i], 0, copia[i], 0, n);
        }
        return copia;
    }
}
