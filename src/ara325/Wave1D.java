package ara325;

/**
 * Onda 1D: u_tt = c²·u_xx pelo esquema explícito (leapfrog).
 *
 * <p>u[i]^(n+1) = 2u[i]^n − u[i]^(n−1) + C²·(u[i+1]^n − 2u[i]^n +
 * u[i−1]^n), com C = c·dt/dx (número de Courant). A condição CFL
 * exige C ≤ 1 — acima disso a solução explode, e o construtor recusa
 * o valor em vez de mascarar a instabilidade.</p>
 *
 * <p>O primeiro passo usa a fórmula de Taylor para velocidade inicial
 * zero: u^1 = u^0 + (C²/2)·Δ²u^0. Contornos: fixo (u = 0 nas bordas,
 * reflexão com inversão) e livre (derivada zero, reflexão sem
 * inversão, via ponto fantasma).</p>
 */
public class Wave1D {

    public static final double L = 1.0;

    private final int n;
    private final double dx;
    private final double c;
    private final double cf;
    private final String contorno;
    private double[] u;
    private double[] uPrev;
    private double t;
    private boolean firstStep;

    public Wave1D(int n, double c, double cf, String modo, String contorno) {
        this(n, c, cf, modo, contorno, true);
    }

    /**
     * Construtor interno (só para testes): com validar = false, permite
     * CFL instável para demonstrar a explosão do esquema. O construtor
     * público sempre valida e recusa CFL &gt; 1.
     */
    Wave1D(int n, double c, double cf, String modo, String contorno, boolean validar) {
        if (n < 3) {
            throw new IllegalArgumentException("n deve ser pelo menos 3.");
        }
        if (c <= 0) {
            throw new IllegalArgumentException("c (velocidade da onda) deve ser positivo.");
        }
        if (cf <= 0 || (validar && cf > 1.0)) {
            throw new IllegalArgumentException(
                "CFL = " + cf + " fora da faixa estável. O esquema explícito da onda "
                + "exige C = c·dt/dx ≤ 1; use C ≤ 1 (por exemplo, --cfl 1.0).");
        }
        if (!"fixo".equals(contorno) && !"livre".equals(contorno)) {
            throw new IllegalArgumentException(
                "Contorno desconhecido: " + contorno + ". Use fixo ou livre.");
        }
        this.n = n;
        this.dx = L / (n - 1);
        this.c = c;
        this.cf = cf;
        this.contorno = contorno;
        this.u = new double[n];
        this.uPrev = new double[n];
        this.t = 0.0;
        this.firstStep = true;
        init(modo);
        System.arraycopy(u, 0, uPrev, 0, n);
    }

    private void init(String modo) {
        for (int i = 0; i < n; i++) {
            double x = i * dx;
            switch (modo) {
                case "pulso":
                    u[i] = Math.exp(-Math.pow((x - 0.5) / 0.08, 2));
                    break;
                case "seno":
                    u[i] = Math.sin(Math.PI * x);
                    break;
                default:
                    throw new IllegalArgumentException(
                        "Modo desconhecido: " + modo + ". Use pulso ou seno.");
            }
        }
        if ("fixo".equals(contorno)) {
            u[0] = 0.0;
            u[n - 1] = 0.0;
        }
    }

    /** Passo de tempo dt = C·dx/c. */
    public double dt() {
        return cf * dx / c;
    }

    /** Segundo laplaciano discreto no ponto i (com contorno). */
    private double laplacian(double[] v, int i) {
        if (i == 0) {
            if ("livre".equals(contorno)) {
                return 2 * v[1] - 2 * v[0];
            }
            return 0.0;
        }
        if (i == n - 1) {
            if ("livre".equals(contorno)) {
                return 2 * v[n - 2] - 2 * v[n - 1];
            }
            return 0.0;
        }
        return v[i + 1] - 2 * v[i] + v[i - 1];
    }

    /** Um passo do esquema leapfrog. */
    public void step() {
        double[] novo = new double[n];
        if (firstStep) {
            // Velocidade inicial zero: u^1 = u^0 + (C²/2)·Δ²u^0.
            for (int i = 0; i < n; i++) {
                novo[i] = u[i] + 0.5 * cf * cf * laplacian(u, i);
            }
            firstStep = false;
        } else {
            for (int i = 0; i < n; i++) {
                novo[i] = 2 * u[i] - uPrev[i] + cf * cf * laplacian(u, i);
            }
        }
        if ("fixo".equals(contorno)) {
            novo[0] = 0.0;
            novo[n - 1] = 0.0;
        }
        uPrev = u;
        u = novo;
        t += dt();
    }

    public void run(int passos) {
        for (int k = 0; k < passos; k++) {
            step();
        }
    }

    public double valueAt(double x) {
        int i = (int) Math.round(x / dx);
        i = Math.max(0, Math.min(n - 1, i));
        return u[i];
    }

    public double maxAbs() {
        double m = 0.0;
        for (double v : u) {
            m = Math.max(m, Math.abs(v));
        }
        return m;
    }

    /**
     * Energia discreta: cinética (velocidade centrada) + potencial
     * (tensão elástica c²·u_x²). Com CFL ≤ 1 ela se conserva
     * aproximadamente — o esquema não cria nem destrói energia.
     */
    public double energy() {
        double dt = dt();
        double cinetica = 0.0;
        for (int i = 0; i < n; i++) {
            double v = (u[i] - uPrev[i]) / dt;
            cinetica += v * v;
        }
        double potencial = 0.0;
        for (int i = 0; i < n - 1; i++) {
            double d = (u[i + 1] - u[i]) / dx;
            potencial += c * c * d * d;
        }
        return (cinetica + potencial) * dx;
    }

    public int getN() {
        return n;
    }

    public double getDx() {
        return dx;
    }

    public double getC() {
        return c;
    }

    public double getCf() {
        return cf;
    }

    public double getT() {
        return t;
    }

    public String getContorno() {
        return contorno;
    }

    public double[] getU() {
        return u.clone();
    }

    public double x(int i) {
        return i * dx;
    }
}
