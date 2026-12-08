// Java é a linguagem principal do projeto.
package ara325;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

/**
 * ARA 325 — agente de equações diferenciais parciais (EDPs).
 *
 * <p>"O futuro de cada ponto depende dos vizinhos."</p>
 *
 * <p>Uso: java -jar ara325.jar [--version | demo | calor | calor2d |
 * onda | laplace | poisson | serve]. Sem argumentos, roda o demo.</p>
 */
public class Main {

    public static final String VERSION = "ARA 325 1.0.0";

    public static void main(String[] args) {
        // Saída em UTF-8 em qualquer locale (senão os acentos e os
        // símbolos π, α e → viram "?" quando file.encoding é ASCII).
        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        } catch (Exception ignored) {
            // Segue com a saída padrão.
        }
        if (args.length == 0) {
            demo();
            return;
        }
        String cmd = args[0];
        try {
            switch (cmd) {
                case "--version":
                    System.out.println(VERSION);
                    break;
                case "--help":
                case "-h":
                case "help":
                    usage();
                    break;
                case "demo":
                    demo();
                    break;
                case "calor":
                    cmdCalor(args);
                    break;
                case "calor2d":
                    cmdCalor2d(args);
                    break;
                case "onda":
                    cmdOnda(args);
                    break;
                case "laplace":
                    cmdLaplace(args);
                    break;
                case "poisson":
                    cmdPoisson(args);
                    break;
                case "serve":
                    cmdServe(args);
                    break;
                default:
                    erro("Comando desconhecido: " + cmd);
                    usage();
                    System.exit(1);
            }
        } catch (IllegalArgumentException e) {
            erro(e.getMessage());
            System.exit(1);
        }
    }

    static void erro(String msg) {
        System.err.println("Erro: " + msg);
    }

    static void usage() {
        System.out.println("ARA 325 — agente de equações diferenciais parciais");
        System.out.println("Uso: java -jar ara325.jar <comando> [opções]");
        System.out.println();
        System.out.println("Comandos:");
        System.out.println("  --version            mostra a versão");
        System.out.println("  demo                 demonstração das 4 EDPs");
        System.out.println("  calor [--n 50] [--passos 100] [--r 0.4] [--modo gaussiano|seno|degrau]");
        System.out.println("        [--contorno dirichlet|neumann]");
        System.out.println("  calor2d [--n 30] [--passos 200] [--r 0.2]");
        System.out.println("  onda [--n 50] [--passos 100] [--c 1.0] [--cfl 1.0] [--modo pulso|seno]");
        System.out.println("       [--contorno fixo|livre]");
        System.out.println("  laplace [--n 20] [--metodo jacobi|gauss-seidel|sor] [--tol 1e-6] [--maxiter 10000]");
        System.out.println("  poisson [--n 20] [--fonte centro|gaussiana] [--tol 1e-6]");
        System.out.println("  serve [--port 3250]  servidor web em 127.0.0.1");
        System.out.println();
        System.out.println("Estabilidade: o calor explícito exige r ≤ 0.5 (2D: r ≤ 0.25);");
        System.out.println("a onda exige CFL = c·dt/dx ≤ 1. Valores fora da faixa são recusados.");
    }

    // ---------- parser de opções ----------

    /** Lê pares --chave valor (ou --chave=valor); recusa opções desconhecidas. */
    static Map<String, String> parseOpts(String[] args, Set<String> permitidas) {
        Map<String, String> opts = new HashMap<>();
        for (int i = 1; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--")) {
                throw new IllegalArgumentException("Argumento inesperado: " + a + ". Opções começam com --.");
            }
            String chave;
            String valor;
            int eq = a.indexOf('=');
            if (eq >= 0) {
                chave = a.substring(2, eq);
                valor = a.substring(eq + 1);
            } else {
                chave = a.substring(2);
                if (i + 1 >= args.length) {
                    throw new IllegalArgumentException("A opção --" + chave + " precisa de um valor.");
                }
                valor = args[++i];
            }
            if (!permitidas.contains(chave)) {
                throw new IllegalArgumentException("Opção desconhecida: --" + chave + ".");
            }
            opts.put(chave, valor);
        }
        return opts;
    }

    static int optInt(Map<String, String> opts, String nome, int padrao) {
        String v = opts.get(nome);
        if (v == null) {
            return padrao;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido para --" + nome + ": " + v + " (esperado um inteiro).");
        }
    }

    static double optDouble(Map<String, String> opts, String nome, double padrao) {
        String v = opts.get(nome);
        if (v == null) {
            return padrao;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido para --" + nome + ": " + v + " (esperado um número).");
        }
    }

    static String fmt(double v) {
        return String.format(Locale.US, "%.6f", v);
    }

    static String fmt4(double v) {
        return String.format(Locale.US, "%.4f", v);
    }

    /** Imprime o perfil 1D em 11 pontos (x = 0, 0.1, ..., 1.0). */
    static void printProfile(double[] u, int n) {
        for (int k = 0; k <= 10; k++) {
            double x = k / 10.0;
            int i = (int) Math.round(x * (n - 1));
            System.out.println("  x = " + String.format(Locale.US, "%.1f", x)
                + "  u = " + fmt(u[i]));
        }
    }

    // ---------- demo ----------

    static void demo() {
        System.out.println("ARA 325 — Equações diferenciais parciais");
        System.out.println("\"O futuro de cada ponto depende dos vizinhos.\"");
        System.out.println();

        // [1] Calor 1D com comparação exata.
        System.out.println("[1] Calor 1D — u_t = u_xx, seno, n=51, r=0.4, 625 passos (t=0.1000)");
        Heat1D calor = new Heat1D(51, 0.4, "seno", "dirichlet");
        calor.run(625);
        double num = calor.valueAt(0.5);
        double exato = Exact.heatSine(0.5, 0.1);
        System.out.println("  u(0.5, t=0.1) numérico = " + fmt(num));
        System.out.println("  u(0.5, t=0.1) exato    = " + fmt(exato) + "  (sin(πx)·exp(−π²t))");
        System.out.println("  erro = " + fmt(Math.abs(num - exato)));
        System.out.println();

        // [2] Calor 2D.
        System.out.println("[2] Calor 2D — placa 30×30, ponto quente no centro, r=0.2, 200 passos");
        Heat2D placa = new Heat2D(30, 0.2);
        double max0 = placa.max();
        placa.run(200);
        System.out.println("  máximo inicial = " + fmt(max0) + "  →  máximo final = " + fmt(placa.max()));
        System.out.println("  centro esfriou para " + fmt(placa.centerValue()) + " (o calor se espalhou)");
        System.out.println();

        // [3] Onda 1D.
        System.out.println("[3] Onda 1D — corda, seno, n=41, C=1.0");
        Wave1D onda = new Wave1D(41, 1.0, 1.0, "seno", "fixo");
        onda.run(10);
        System.out.println("  u(0.5, t=0.25) = " + fmt(onda.valueAt(0.5)) + "  (exato cos(π/4) = 0.707107)");
        onda.run(10);
        System.out.println("  u(0.5, t=0.50) = " + fmt(onda.valueAt(0.5)) + "  (exato cos(π/2) = 0.000000)");
        System.out.println();

        // [4] Laplace 2D, três métodos.
        System.out.println("[4] Laplace 2D — topo sin(πx), n=21, tol=1e-6");
        for (String metodo : new String[]{"jacobi", "gauss-seidel", "sor"}) {
            Laplace lap = new Laplace(21, metodo, 1e-6, 10000);
            int it = lap.solve();
            System.out.println("  " + String.format("%-13s", metodo) + " iterações = " + it
                + "   resíduo = " + fmt(lap.getResidual())
                + "   centro = " + fmt(lap.centerValue()));
        }
        System.out.println("  centro exato = " + fmt(Exact.laplaceCenter())
            + "  (sin(πx)·sinh(πy)/sinh(π) em (0.5, 0.5))");
    }

    // ---------- comandos ----------

    static void cmdCalor(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("n");
        permitidas.add("passos");
        permitidas.add("r");
        permitidas.add("modo");
        permitidas.add("contorno");
        Map<String, String> o = parseOpts(args, permitidas);
        int n = optInt(o, "n", 50);
        int passos = optInt(o, "passos", 100);
        double r = optDouble(o, "r", 0.4);
        String modo = o.getOrDefault("modo", "gaussiano");
        String contorno = o.getOrDefault("contorno", "dirichlet");
        if (passos < 0) {
            throw new IllegalArgumentException("passos deve ser maior ou igual a 0.");
        }
        Heat1D h = new Heat1D(n, r, modo, contorno);
        h.run(passos);
        System.out.println("Calor 1D — modo " + modo + ", contorno " + contorno
            + ", n=" + n + ", r=" + r + ", passos=" + passos + ", t=" + fmt(h.getT()));
        System.out.println("  máximo = " + fmt(h.max()) + "   mínimo = " + fmt(h.min()));
        System.out.println("  u(0.5) = " + fmt(h.valueAt(0.5)));
        if ("neumann".equals(contorno)) {
            System.out.println("  energia (integral) = " + fmt(h.totalEnergy()) + " (conservada)");
        }
        System.out.println("  perfil final:");
        printProfile(h.getU(), n);
    }

    static void cmdCalor2d(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("n");
        permitidas.add("passos");
        permitidas.add("r");
        Map<String, String> o = parseOpts(args, permitidas);
        int n = optInt(o, "n", 30);
        int passos = optInt(o, "passos", 200);
        double r = optDouble(o, "r", 0.2);
        if (passos < 0) {
            throw new IllegalArgumentException("passos deve ser maior ou igual a 0.");
        }
        Heat2D h = new Heat2D(n, r);
        double max0 = h.max();
        h.run(passos);
        System.out.println("Calor 2D — placa " + n + "×" + n + ", r=" + r
            + ", passos=" + passos + ", t=" + fmt(h.getT()));
        System.out.println("  máximo inicial = " + fmt(max0) + "  →  máximo final = " + fmt(h.max()));
        System.out.println("  centro = " + fmt(h.centerValue()));
        System.out.println("  mapa do campo:");
        System.out.print(h.asciiMap());
    }

    static void cmdOnda(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("n");
        permitidas.add("passos");
        permitidas.add("c");
        permitidas.add("cfl");
        permitidas.add("modo");
        permitidas.add("contorno");
        Map<String, String> o = parseOpts(args, permitidas);
        int n = optInt(o, "n", 50);
        int passos = optInt(o, "passos", 100);
        double c = optDouble(o, "c", 1.0);
        double cfl = optDouble(o, "cfl", 1.0);
        String modo = o.getOrDefault("modo", "pulso");
        String contorno = o.getOrDefault("contorno", "fixo");
        if (passos < 0) {
            throw new IllegalArgumentException("passos deve ser maior ou igual a 0.");
        }
        Wave1D w = new Wave1D(n, c, cfl, modo, contorno);
        double energia0 = w.energy();
        w.run(passos);
        System.out.println("Onda 1D — modo " + modo + ", contorno " + contorno
            + ", n=" + n + ", c=" + c + ", CFL=" + cfl + ", passos=" + passos + ", t=" + fmt(w.getT()));
        System.out.println("  máximo |u| = " + fmt(w.maxAbs()) + "   u(0.5) = " + fmt(w.valueAt(0.5)));
        System.out.println("  energia inicial = " + fmt(energia0) + "  →  energia final = " + fmt(w.energy()));
        System.out.println("  perfil final:");
        printProfile(w.getU(), n);
    }

    static void cmdLaplace(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("n");
        permitidas.add("metodo");
        permitidas.add("tol");
        permitidas.add("maxiter");
        Map<String, String> o = parseOpts(args, permitidas);
        int n = optInt(o, "n", 20);
        String metodo = o.getOrDefault("metodo", "sor");
        double tol = optDouble(o, "tol", 1e-6);
        int maxiter = optInt(o, "maxiter", 10000);
        Laplace l = new Laplace(n, metodo, tol, maxiter);
        int it = l.solve();
        System.out.println("Laplace 2D — método " + metodo + ", n=" + n + ", tol=" + tol);
        System.out.println("  iterações = " + it + "   resíduo final = " + fmt(l.getResidual()));
        System.out.println("  centro = " + fmt(l.centerValue())
            + "  (exato " + fmt(Exact.laplaceCenter()) + ")");
    }

    static void cmdPoisson(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("n");
        permitidas.add("fonte");
        permitidas.add("tol");
        permitidas.add("maxiter");
        Map<String, String> o = parseOpts(args, permitidas);
        int n = optInt(o, "n", 20);
        String fonte = o.getOrDefault("fonte", "centro");
        double tol = optDouble(o, "tol", 1e-6);
        int maxiter = optInt(o, "maxiter", 10000);
        Poisson p = new Poisson(n, fonte, tol, maxiter);
        int it = p.solve();
        int[] loc = p.maxLocation();
        System.out.println("Poisson 2D — fonte " + fonte + ", n=" + n + ", tol=" + tol);
        System.out.println("  iterações = " + it + "   resíduo final = " + fmt(p.getResidual()));
        System.out.println("  máximo = " + fmt(p.maxValue()) + " em (i=" + loc[0] + ", j=" + loc[1] + ")");
    }

    static void cmdServe(String[] args) {
        Set<String> permitidas = new HashSet<>();
        permitidas.add("port");
        Map<String, String> o = parseOpts(args, permitidas);
        int port = optInt(o, "port", 3250);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port deve estar entre 1 e 65535.");
        }
        try {
            HttpServer server = Web.start(port);
            int real = server.getAddress().getPort();
            System.out.println("ARA 325 — servidor em http://127.0.0.1:" + real);
            System.out.println("Pressione Ctrl+C para parar.");
            new CountDownLatch(1).await();
        } catch (IOException e) {
            erro("Não foi possível iniciar o servidor na porta " + port + ": " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
