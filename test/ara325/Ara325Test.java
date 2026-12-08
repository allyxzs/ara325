package ara325;

import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Harness de testes do ARA 325 (sem JUnit): roda as asserções, imprime
 * "N passed, 0 failed" e sai com código não-zero se algo falhar.
 */
public class Ara325Test {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String nome, boolean cond) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + nome);
        }
    }

    private static void approx(String nome, double obtido, double esperado, double tol) {
        check(nome + " (esperado " + esperado + ", obtido " + obtido + ")",
            Math.abs(obtido - esperado) <= tol);
    }

    public static void main(String[] args) throws Exception {
        testCalor1d();
        testCalor2d();
        testOnda();
        testLaplace();
        testPoisson();
        testJsonSvg();
        testWeb();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- Calor 1D ----------

    static void testCalor1d() {
        // Solução exata: seno, n=51, r=0.4, 625 passos -> t=0.1, u(0.5) ≈ 0.3727.
        Heat1D h = new Heat1D(51, 0.4, "seno", "dirichlet");
        h.run(625);
        approx("calor seno exato em t=0.1", h.valueAt(0.5), Exact.heatSine(0.5, 0.1), 1e-3);
        check("calor tempo t=0.1", Math.abs(h.getT() - 0.1) < 1e-9);

        // O modo seno preserva a forma: u(x)/sin(πx) é o mesmo em todo x.
        // (x = 0.26 e x = 0.5 são pontos da grade com n=51, dx=0.02.)
        Heat1D forma = new Heat1D(51, 0.4, "seno", "dirichlet");
        forma.run(100);
        double razao1 = forma.valueAt(0.26) / Math.sin(Math.PI * 0.26);
        double razao2 = forma.valueAt(0.5) / Math.sin(Math.PI * 0.5);
        approx("calor seno preserva forma", razao1, razao2, 1e-6);

        // r=0.6 com degrau (rico em altas frequências) explode: o modo
        // mais alto tem |λ| = |1 − 4·0.6| = 1.4 e cresce a cada passo.
        // Usa o construtor interno, pois o público recusa r > 0.5.
        Heat1D instavel = new Heat1D(51, 0.6, "degrau", "dirichlet", false);
        instavel.run(100);
        check("calor r=0.6 instável (amplitude explode)", instavel.maxAbs() > 10.0);

        // O construtor público recusa r > 0.5 em vez de mascarar a instabilidade.
        boolean rRecusado = false;
        try {
            new Heat1D(51, 0.6, "seno", "dirichlet");
        } catch (IllegalArgumentException e) {
            rRecusado = true;
        }
        check("calor r=0.6 recusado pelo construtor", rRecusado);

        // No limite r=0.5 o esquema ainda é estável.
        Heat1D limite = new Heat1D(51, 0.5, "seno", "dirichlet");
        limite.run(100);
        check("calor r=0.5 estável", limite.maxAbs() <= 1.0 + 1e-9);

        // Bordas Neumann conservam a energia (integral trapezoidal).
        Heat1D neu = new Heat1D(51, 0.4, "gaussiano", "neumann");
        double e0 = neu.totalEnergy();
        neu.run(500);
        check("calor Neumann conserva energia", Math.abs(neu.totalEnergy() - e0) < 1e-6);

        // Bordas Dirichlet permanecem em 0.
        Heat1D dir = new Heat1D(51, 0.4, "gaussiano", "dirichlet");
        dir.run(100);
        double[] ud = dir.getU();
        check("calor Dirichlet bordas em 0", ud[0] == 0.0 && ud[ud.length - 1] == 0.0);

        // Condição inicial degrau: máximo 1, mínimo 0.
        Heat1D degrau = new Heat1D(51, 0.4, "degrau", "dirichlet");
        check("calor degrau inicial max=1 min=0",
            Math.abs(degrau.max() - 1.0) < 1e-12 && Math.abs(degrau.min()) < 1e-12);

        // O pico gaussiano decai com o tempo.
        Heat1D gauss = new Heat1D(51, 0.4, "gaussiano", "dirichlet");
        gauss.run(200);
        check("calor gaussiano decai", gauss.max() < 1.0);
    }

    // ---------- Calor 2D ----------

    static void testCalor2d() {
        Heat2D h = new Heat2D(30, 0.2);
        check("calor2d centro inicial = 1", Math.abs(h.centerValue() - 1.0) < 1e-12);
        double anterior = h.max();
        boolean monotonico = true;
        for (int k = 0; k < 200; k++) {
            h.step();
            double m = h.max();
            if (m > anterior + 1e-12) {
                monotonico = false;
            }
            anterior = m;
        }
        check("calor2d máximo decai monotonicamente", monotonico);
        check("calor2d centro esfria", h.centerValue() < 1.0);
        check("calor2d máximo final < 0.5", h.max() < 0.5);
        double[][] g = h.getGrid();
        check("calor2d bordas permanecem em 0",
            g[0][0] == 0.0 && g[29][0] == 0.0 && g[0][29] == 0.0 && g[29][29] == 0.0);
        boolean rInvalido = false;
        try {
            new Heat2D(30, 0.3);
        } catch (IllegalArgumentException e) {
            rInvalido = true;
        }
        check("calor2d r=0.3 recusado", rInvalido);
        Heat2D longo = new Heat2D(30, 0.2);
        longo.run(2000);
        check("calor2d após 2000 passos máximo < 0.1", longo.max() < 0.1);
    }

    // ---------- Onda 1D ----------

    static void testOnda() {
        Wave1D w = new Wave1D(41, 1.0, 1.0, "seno", "fixo");
        w.run(10);
        approx("onda seno em t=0.25", w.valueAt(0.5), 0.7071, 1e-2);
        w.run(10);
        approx("onda seno em t=0.5", w.valueAt(0.5), 0.0, 1e-2);

        // Pulso reflete com inversão em contorno fixo.
        Wave1D fixo = new Wave1D(51, 1.0, 1.0, "pulso", "fixo");
        fixo.run(45);
        check("onda pulso reflete invertido (fixo)", fixo.valueAt(0.5) < -0.05);

        // Pulso reflete sem inversão em contorno livre.
        Wave1D livre = new Wave1D(51, 1.0, 1.0, "pulso", "livre");
        livre.run(45);
        check("onda pulso reflete sem inversão (livre)", livre.valueAt(0.5) > 0.05);

        // CFL = 1.1 explode (usa o construtor interno; o público recusa).
        Wave1D instavel = new Wave1D(51, 1.0, 1.1, "seno", "fixo", false);
        instavel.run(300);
        check("onda CFL=1.1 instável", instavel.maxAbs() > 10.0);

        boolean cflInvalido = false;
        try {
            new Wave1D(51, 1.0, 1.2, "seno", "fixo");
        } catch (IllegalArgumentException e) {
            cflInvalido = true;
        }
        check("onda CFL=1.2 recusado pelo construtor", cflInvalido);

        // Energia aproximadamente conservada com CFL ≤ 1.
        Wave1D e = new Wave1D(41, 1.0, 1.0, "seno", "fixo");
        double e0 = e.energy();
        e.run(100);
        double e1 = e.energy();
        check("onda energia conservada (CFL=1)", Math.abs(e1 - e0) / e0 < 0.05);

        Wave1D b = new Wave1D(41, 1.0, 1.0, "seno", "fixo");
        b.run(50);
        double[] u = b.getU();
        check("onda bordas fixas em 0", u[0] == 0.0 && u[u.length - 1] == 0.0);
    }

    // ---------- Laplace ----------

    static void testLaplace() {
        Laplace sor = new Laplace(21, "sor", 1e-6, 10000);
        int itSor = sor.solve();
        check("laplace SOR resíduo < tol", sor.getResidual() < 1e-6);
        approx("laplace centro ≈ 0.1993", sor.centerValue(), Exact.laplaceCenter(), 1e-2);

        Laplace jacobi = new Laplace(21, "jacobi", 1e-6, 10000);
        int itJacobi = jacobi.solve();
        check("laplace Jacobi resíduo < tol", jacobi.getResidual() < 1e-6);

        Laplace gs = new Laplace(21, "gauss-seidel", 1e-6, 10000);
        int itGs = gs.solve();
        check("laplace Gauss-Seidel resíduo < tol", gs.getResidual() < 1e-6);

        check("laplace métodos concordam no centro",
            Math.abs(sor.centerValue() - jacobi.centerValue()) < 1e-4
            && Math.abs(sor.centerValue() - gs.centerValue()) < 1e-4);
        check("laplace SOR usa menos iterações que Jacobi", itSor < itJacobi);
        check("laplace Gauss-Seidel usa menos iterações que Jacobi", itGs < itJacobi);

        double[][] g = sor.getGrid();
        approx("laplace topo = sin(πx) em x=0.25", g[5][20], Math.sin(Math.PI * 0.25), 1e-9);
        check("laplace bordas laterais em 0", g[0][10] == 0.0 && g[20][10] == 0.0 && g[10][0] == 0.0);

        Laplace curto = new Laplace(21, "sor", 1e-6, 5);
        int itCurto = curto.solve();
        check("laplace respeita maxiter", itCurto == 5 && curto.getResidual() > 1e-6);
    }

    // ---------- Poisson ----------

    static void testPoisson() {
        Poisson p = new Poisson(21, "centro", 1e-6, 10000);
        p.solve();
        check("poisson resíduo < tol (centro)", p.getResidual() < 1e-6);
        check("poisson pico positivo", p.maxValue() > 0.0);
        int[] loc = p.maxLocation();
        check("poisson máximo no centro da fonte",
            loc[0] == 10 && loc[1] == 10);

        Poisson g = new Poisson(21, "gaussiana", 1e-6, 10000);
        g.solve();
        check("poisson resíduo < tol (gaussiana)", g.getResidual() < 1e-6);
        int[] locg = g.maxLocation();
        check("poisson gaussiana máximo no centro",
            Math.abs(locg[0] - 10) <= 1 && Math.abs(locg[1] - 10) <= 1);
    }

    // ---------- JSON e SVG ----------

    static void testJsonSvg() {
        Heat1D h = new Heat1D(51, 0.4, "seno", "dirichlet");
        h.run(625);
        String jcalor = Json.calor(h, "seno");
        check("json calor tem chave u", jcalor.contains("\"u\""));
        check("json calor tem chave exato", jcalor.contains("\"exato\""));
        check("json calor tem erroMax", jcalor.contains("\"erroMax\""));

        double[] x = new double[51];
        for (int i = 0; i < 51; i++) {
            x[i] = h.x(i);
        }
        String svgPerfil = Svg.profile(x, h.getU(), "teste");
        check("svg perfil tem <svg", svgPerfil.contains("<svg"));
        check("svg perfil tem polyline", svgPerfil.contains("polyline"));

        Heat2D h2 = new Heat2D(30, 0.2);
        h2.run(100);
        String svgMapa = Svg.heatmap(h2.getGrid(), "teste");
        check("svg heatmap tem <svg", svgMapa.contains("<svg"));
        check("svg heatmap tem rect", svgMapa.contains("<rect"));

        Wave1D w = new Wave1D(41, 1.0, 1.0, "seno", "fixo");
        w.run(10);
        double[] x41 = new double[41];
        for (int i = 0; i < 41; i++) {
            x41[i] = w.x(i);
        }
        String svgOnda = Svg.profile(x41, w.getU(), "teste");
        check("svg onda tem polyline", svgOnda.contains("polyline"));

        Laplace l = new Laplace(21, "sor", 1e-6, 10000);
        l.solve();
        String jlap = Json.laplace(l);
        check("json laplace tem chave centro", jlap.contains("\"centro\""));
        check("json laplace tem iteracoes", jlap.contains("\"iteracoes\""));
        String svgLap = Svg.heatmap(l.getGrid(), "teste");
        check("svg laplace tem rect", svgLap.contains("<rect"));

        Poisson p = new Poisson(21, "centro", 1e-6, 10000);
        p.solve();
        String jpoi = Json.poisson(p);
        check("json poisson tem chave maximo", jpoi.contains("\"maximo\""));
    }

    // ---------- Web ----------
    //
    // Os testes web usam o curl (via ProcessBuilder), e não o
    // HttpURLConnection do Java: em ambientes com sandbox de rede, as
    // conexões TCP de processos Java para o loopback são interceptadas
    // (o servidor funciona — o curl alcança todos os endpoints —, mas
    // o cliente HTTP do próprio Java recebe "Invalid Http response").
    // O curl está disponível no CI (ubuntu-latest) e no ambiente local.

    static class Resp {
        int code;
        String body;
    }

    /** GET/POST com curl; devolve código HTTP e corpo. */
    static Resp request(String base, String caminho, String metodo) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
            "curl", "-s", "-w", "\n__CODE__:%{http_code}", "-X", metodo,
            "--max-time", "10", base + caminho);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String saida;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                p.getInputStream(), StandardCharsets.UTF_8))) {
            saida = br.lines().collect(Collectors.joining("\n"));
        }
        boolean terminou = p.waitFor(15, java.util.concurrent.TimeUnit.SECONDS);
        if (!terminou) {
            p.destroyForcibly();
            throw new IOException("curl excedeu o tempo para " + caminho);
        }
        Resp r = new Resp();
        int idx = saida.lastIndexOf("\n__CODE__:");
        if (idx < 0) {
            r.code = -1;
            r.body = saida;
        } else {
            r.body = saida.substring(0, idx);
            r.code = Integer.parseInt(saida.substring(idx + 10).trim());
        }
        return r;
    }

    /** true se o curl NÃO consegue conectar (porta fechada). */
    static boolean curlFalha(String base, String caminho) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
            "curl", "-s", "-o", "/dev/null", "--max-time", "3", base + caminho);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        p.waitFor(10, java.util.concurrent.TimeUnit.SECONDS);
        return p.exitValue() != 0;
    }

    static void testWeb() throws Exception {
        HttpServer server = Web.start(0);
        int port = server.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;
        try {
            Resp raiz = request(base, "/", "GET");
            check("web / retorna 200", raiz.code == 200);
            check("web / contém ARA 325", raiz.body.contains("ARA 325"));

            Resp calor = request(base, "/api/calor?sinal=seno&n=50&passos=100&r=0.4", "GET");
            check("web /api/calor retorna 200", calor.code == 200);
            check("web /api/calor é JSON com u", calor.body.contains("\"u\""));

            Resp semSinal = request(base, "/api/calor", "GET");
            check("web /api/calor sem sinal retorna 400", semSinal.code == 400);

            Resp rInvalido = request(base, "/api/calor?sinal=seno&r=0.6", "GET");
            check("web /api/calor r=0.6 retorna 400", rInvalido.code == 400);

            Resp desconhecida = request(base, "/rota-que-nao-existe", "GET");
            check("web rota desconhecida retorna 404", desconhecida.code == 404);

            Resp post = request(base, "/", "POST");
            check("web POST retorna 405", post.code == 405);

            Resp onda = request(base, "/api/onda?modo=seno&n=50&passos=100", "GET");
            check("web /api/onda retorna 200", onda.code == 200);
            check("web /api/onda é JSON com energia", onda.body.contains("\"energia\""));

            Resp lapSvg = request(base, "/api/laplace.svg?n=20&metodo=sor", "GET");
            check("web /api/laplace.svg retorna 200", lapSvg.code == 200);
            check("web /api/laplace.svg contém <svg", lapSvg.body.contains("<svg"));

            Resp poi = request(base, "/api/poisson?fonte=centro", "GET");
            check("web /api/poisson retorna 200", poi.code == 200);
            check("web /api/poisson é JSON com maximo", poi.body.contains("\"maximo\""));

            Resp calor2d = request(base, "/api/calor2d.svg?n=30&passos=200", "GET");
            check("web /api/calor2d.svg retorna 200", calor2d.code == 200);
            check("web /api/calor2d.svg contém rect", calor2d.body.contains("<rect"));

            Resp ondaSvg = request(base, "/api/onda.svg?modo=pulso&n=50&passos=100", "GET");
            check("web /api/onda.svg retorna 200", ondaSvg.code == 200);

            Resp lap = request(base, "/api/laplace?n=20&metodo=sor", "GET");
            check("web /api/laplace retorna 200", lap.code == 200);
        } finally {
            server.stop(0);
        }
        // Confirma que a porta fechou após o stop (o curl não conecta).
        check("web porta fechada após stop", curlFalha(base, "/"));
    }
}
