package ara325;

/**
 * Calor 1D: u_t = α·u_xx pelo esquema explícito FTCS.
 *
 * <p>u[i]^(n+1) = u[i]^n + r·(u[i+1]^n − 2u[i]^n + u[i−1]^n), com
 * r = α·dt/dx². O esquema é estável somente se r ≤ 1/2 — acima disso
 * a solução oscila e explode, e o construtor recusa o valor em vez
 * de mascarar a instabilidade.</p>
 *
 * <p>Contornos: Dirichlet (bordas fixas em 0) e Neumann (bordas
 * isoladas, fluxo zero, via ponto fantasma). Com Neumann, a energia
 * total — integral trapezoidal do perfil — é conservada.</p>
 */
public class Heat1D {

    public static final double ALPHA = 1.0;
    public static final double L = 1.0;

    private final int n;
    private final double dx;
    private final double r;
    private final String contorno;
    private final double[] u;
    private double t;

    public Heat1D(int n, double r, String modo, String contorno) {
        this(n, r, modo, contorno, true);
    }

    /**
     * Construtor interno (só para testes): com validar = false, permite
     * r instável para demonstrar a explosão do esquema. O construtor
     * público sempre valida e recusa r &gt; 0.5.
     */
    Heat1D(int n, double r, String modo, String contorno, boolean validar) {
        if (n < 3) {
            throw new IllegalArgumentException("n deve ser pelo menos 3.");
        }
        if (r <= 0 || (validar && r > 0.5)) {
            throw new IllegalArgumentException(
                "r = " + r + " fora da faixa estável. O esquema explícito do calor "
                + "exige r = α·dt/dx² ≤ 1/2; use r ≤ 0.5 (por exemplo, --r 0.4).");
        }
        if (!"dirichlet".equals(contorno) && !"neumann".equals(contorno)) {
            throw new IllegalArgumentException(
                "Contorno desconhecido: " + contorno + ". Use dirichlet ou neumann.");
        }
        this.n = n;
        this.dx = L / (n - 1);
        this.r = r;
        this.contorno = contorno;
        this.u = new double[n];
        this.t = 0.0;
        init(modo);
    }

    private void init(String modo) {
        for (int i = 0; i < n; i++) {
            double x = i * dx;
            switch (modo) {
                case "gaussiano":
                    u[i] = Math.exp(-Math.pow((x - 0.5) / 0.08, 2));
                    break;
                case "seno":
                    u[i] = Math.sin(Math.PI * x);
                    break;
                case "degrau":
                    u[i] = x < 0.5 ? 1.0 : 0.0;
                    break;
                default:
                    throw new IllegalArgumentException(
                        "Modo desconhecido: " + modo + ". Use gaussiano, seno ou degrau.");
            }
        }
        if ("dirichlet".equals(contorno)) {
            u[0] = 0.0;
            u[n - 1] = 0.0;
        }
    }

    /** Passo de tempo dt = r·dx²/α. */
    public double dt() {
        return r * dx * dx / ALPHA;
    }

    /** Um passo do esquema FTCS. */
    public void step() {
        double[] novo = u.clone();
        for (int i = 1; i < n - 1; i++) {
            novo[i] = u[i] + r * (u[i + 1] - 2 * u[i] + u[i - 1]);
        }
        if ("neumann".equals(contorno)) {
            // Ponto fantasma: u[-1] = u[1] (fluxo zero na borda esquerda).
            novo[0] = u[0] + r * (2 * u[1] - 2 * u[0]);
            novo[n - 1] = u[n - 1] + r * (2 * u[n - 2] - 2 * u[n - 1]);
        } else {
            novo[0] = 0.0;
            novo[n - 1] = 0.0;
        }
        System.arraycopy(novo, 0, u, 0, n);
        t += dt();
    }

    public void run(int passos) {
        for (int k = 0; k < passos; k++) {
            step();
        }
    }

    /** Valor no ponto de grade mais próximo de x. */
    public double valueAt(double x) {
        int i = (int) Math.round(x / dx);
        i = Math.max(0, Math.min(n - 1, i));
        return u[i];
    }

    public double max() {
        double m = u[0];
        for (double v : u) {
            m = Math.max(m, v);
        }
        return m;
    }

    public double min() {
        double m = u[0];
        for (double v : u) {
            m = Math.min(m, v);
        }
        return m;
    }

    public double maxAbs() {
        double m = 0.0;
        for (double v : u) {
            m = Math.max(m, Math.abs(v));
        }
        return m;
    }

    /**
     * Energia total (integral trapezoidal do perfil). Com contorno
     * Neumann ela é conservada exatamente pelo esquema.
     */
    public double totalEnergy() {
        double soma = 0.5 * u[0] + 0.5 * u[n - 1];
        for (int i = 1; i < n - 1; i++) {
            soma += u[i];
        }
        return soma * dx;
    }

    public int getN() {
        return n;
    }

    public double getDx() {
        return dx;
    }

    public double getR() {
        return r;
    }

    public double getT() {
        return t;
    }

    public String getContorno() {
        return contorno;
    }

    /** Cópia do perfil atual. */
    public double[] getU() {
        return u.clone();
    }

    public double x(int i) {
        return i * dx;
    }
}
