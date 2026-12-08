package ara325;

import java.util.Locale;

/** Construção de JSON à mão (sem dependências externas). */
public final class Json {

    private Json() {
    }

    public static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return "0";
        }
        return String.format(Locale.US, "%.6g", v);
    }

    public static String arr(double[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(num(a[i]));
        }
        sb.append("]");
        return sb.toString();
    }

    public static String xs(int n) {
        double[] x = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = (double) i / (n - 1);
        }
        return arr(x);
    }

    /** JSON do calor 1D, com comparação com a solução exata quando sinal=seno. */
    public static String calor(Heat1D h, String sinal) {
        double[] u = h.getU();
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"sinal\":\"").append(sinal).append("\",");
        sb.append("\"n\":").append(h.getN()).append(",");
        sb.append("\"r\":").append(num(h.getR())).append(",");
        sb.append("\"t\":").append(num(h.getT())).append(",");
        sb.append("\"x\":").append(xs(h.getN())).append(",");
        sb.append("\"u\":").append(arr(u));
        if ("seno".equals(sinal)) {
            double[] exato = new double[h.getN()];
            double erro = 0.0;
            for (int i = 0; i < h.getN(); i++) {
                exato[i] = Exact.heatSine(h.x(i), h.getT());
                erro = Math.max(erro, Math.abs(u[i] - exato[i]));
            }
            sb.append(",\"exato\":").append(arr(exato));
            sb.append(",\"erroMax\":").append(num(erro));
        }
        sb.append("}");
        return sb.toString();
    }

    /** JSON da onda 1D. */
    public static String onda(Wave1D w, String modo) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"modo\":\"").append(modo).append("\",");
        sb.append("\"n\":").append(w.getN()).append(",");
        sb.append("\"c\":").append(num(w.getC())).append(",");
        sb.append("\"cfl\":").append(num(w.getCf())).append(",");
        sb.append("\"contorno\":\"").append(w.getContorno()).append("\",");
        sb.append("\"t\":").append(num(w.getT())).append(",");
        sb.append("\"x\":").append(xs(w.getN())).append(",");
        sb.append("\"u\":").append(arr(w.getU())).append(",");
        sb.append("\"energia\":").append(num(w.energy()));
        sb.append("}");
        return sb.toString();
    }

    /** JSON do Laplace 2D. */
    public static String laplace(Laplace l) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"metodo\":\"").append(l.getMetodo()).append("\",");
        sb.append("\"n\":").append(l.getN()).append(",");
        sb.append("\"iteracoes\":").append(l.getIterations()).append(",");
        sb.append("\"residuo\":").append(num(l.getResidual())).append(",");
        sb.append("\"centro\":").append(num(l.centerValue())).append(",");
        sb.append("\"centroExato\":").append(num(Exact.laplaceCenter()));
        sb.append("}");
        return sb.toString();
    }

    /** JSON do Poisson 2D. */
    public static String poisson(Poisson p) {
        int[] loc = p.maxLocation();
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"fonte\":\"").append(p.getFonte()).append("\",");
        sb.append("\"n\":").append(p.getN()).append(",");
        sb.append("\"iteracoes\":").append(p.getIterations()).append(",");
        sb.append("\"residuo\":").append(num(p.getResidual())).append(",");
        sb.append("\"maximo\":").append(num(p.maxValue())).append(",");
        sb.append("\"maxI\":").append(loc[0]).append(",");
        sb.append("\"maxJ\":").append(loc[1]);
        sb.append("}");
        return sb.toString();
    }
}
