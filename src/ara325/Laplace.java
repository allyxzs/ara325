package ara325;

/**
 * Laplace 2D: ∇²u = 0 no quadrado unitário, resolvido por iteração.
 *
 * <p>Condições de contorno: topo u(x, 1) = sin(πx); as outras três
 * bordas valem 0. O interior é atualizado pela média dos 4 vizinhos:
 * u[i][j] = (u[i−1][j] + u[i+1][j] + u[i][j−1] + u[i][j+1]) / 4.</p>
 *
 * <p>Métodos: Jacobi (grade nova a cada iteração), Gauss-Seidel
 * (in-place) e SOR (relaxação sucessiva, com ω ótimo
 * ω = 2/(1 + sin(π/(n−1)))). O critério de parada é o resíduo
 * máximo — o maior desvio da média dos vizinhos — menor que tol.</p>
 */
public class Laplace {

    private final int n;
    private final double dx;
    private final String metodo;
    private final double tol;
    private final int maxIter;
    private final double[][] u;
    private int iterations;
    private double residual;

    public Laplace(int n, String metodo, double tol, int maxIter) {
        if (n < 3) {
            throw new IllegalArgumentException("n deve ser pelo menos 3.");
        }
        if (!"jacobi".equals(metodo) && !"gauss-seidel".equals(metodo) && !"sor".equals(metodo)) {
            throw new IllegalArgumentException(
                "Método desconhecido: " + metodo + ". Use jacobi, gauss-seidel ou sor.");
        }
        if (tol <= 0) {
            throw new IllegalArgumentException("tol deve ser positiva.");
        }
        if (maxIter < 1) {
            throw new IllegalArgumentException("maxiter deve ser pelo menos 1.");
        }
        this.n = n;
        this.dx = 1.0 / (n - 1);
        this.metodo = metodo;
        this.tol = tol;
        this.maxIter = maxIter;
        this.u = new double[n][n];
        this.iterations = 0;
        this.residual = Double.MAX_VALUE;
        // Contorno: topo = sin(πx); demais bordas = 0.
        for (int i = 0; i < n; i++) {
            u[i][n - 1] = Math.sin(Math.PI * i * dx);
        }
    }

    /** ω ótimo do SOR para a grade n×n. */
    public static double optimalOmega(int n) {
        return 2.0 / (1.0 + Math.sin(Math.PI / (n - 1)));
    }

    private double avg(int i, int j) {
        return (u[i - 1][j] + u[i + 1][j] + u[i][j - 1] + u[i][j + 1]) / 4.0;
    }

    private void jacobiStep() {
        double[][] novo = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(u[i], 0, novo[i], 0, n);
        }
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < n - 1; j++) {
                novo[i][j] = avg(i, j);
            }
        }
        for (int i = 0; i < n; i++) {
            System.arraycopy(novo[i], 0, u[i], 0, n);
        }
    }

    private void gsStep(double omega) {
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < n - 1; j++) {
                u[i][j] += omega * (avg(i, j) - u[i][j]);
            }
        }
    }

    /** Maior desvio da média dos vizinhos no interior. */
    public double computeResidual() {
        double m = 0.0;
        for (int i = 1; i < n - 1; i++) {
            for (int j = 1; j < n - 1; j++) {
                m = Math.max(m, Math.abs(u[i][j] - avg(i, j)));
            }
        }
        return m;
    }

    /** Itera até o resíduo ficar menor que tol (ou esgotar maxiter). */
    public int solve() {
        double omega = optimalOmega(n);
        for (int k = 0; k < maxIter; k++) {
            if ("jacobi".equals(metodo)) {
                jacobiStep();
            } else if ("gauss-seidel".equals(metodo)) {
                gsStep(1.0);
            } else {
                gsStep(omega);
            }
            iterations = k + 1;
            residual = computeResidual();
            if (residual < tol) {
                break;
            }
        }
        return iterations;
    }

    /** Valor no centro da grade. */
    public double centerValue() {
        return u[n / 2][n / 2];
    }

    public int getN() {
        return n;
    }

    public String getMetodo() {
        return metodo;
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
