package ara325;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Servidor web local (só JDK: com.sun.net.httpserver.HttpServer).
 *
 * <p>Rotas: / (HTML), /api/calor, /api/calor.svg, /api/calor2d.svg,
 * /api/onda, /api/onda.svg, /api/laplace, /api/laplace.svg e
 * /api/poisson. Parâmetros ausentes ou inválidos devolvem 400, rotas
 * desconhecidas 404 e métodos diferentes de GET 405.</p>
 */
public final class Web {

    private Web() {
    }

    /** Erro de requisição: vira HTTP 400 com a mensagem em pt-BR. */
    static class BadRequest extends RuntimeException {
        BadRequest(String msg) {
            super(msg);
        }
    }

    public static HttpServer start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", new RootHandler());
        server.createContext("/api/calor", new CalorHandler());
        server.createContext("/api/calor.svg", new CalorSvgHandler());
        server.createContext("/api/calor2d.svg", new Calor2dSvgHandler());
        server.createContext("/api/onda", new OndaHandler());
        server.createContext("/api/onda.svg", new OndaSvgHandler());
        server.createContext("/api/laplace", new LaplaceHandler());
        server.createContext("/api/laplace.svg", new LaplaceSvgHandler());
        server.createContext("/api/poisson", new PoissonHandler());
        // Threads daemon: o pool em cache manteria a JVM viva por 60 s
        // após server.stop(0) (keep-alive dos fios ociosos).
        server.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            return t;
        }));
        server.start();
        return server;
    }

    // ---------- utilidades ----------

    static Map<String, String> query(String raw) {
        Map<String, String> params = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return params;
        }
        for (String par : raw.split("&")) {
            int eq = par.indexOf('=');
            String chave = eq >= 0 ? par.substring(0, eq) : par;
            String valor = eq >= 0 ? par.substring(eq + 1) : "";
            params.put(URLDecoder.decode(chave, StandardCharsets.UTF_8),
                URLDecoder.decode(valor, StandardCharsets.UTF_8));
        }
        return params;
    }

    static String required(Map<String, String> params, String nome) {
        String v = params.get(nome);
        if (v == null || v.isEmpty()) {
            throw new BadRequest("Parâmetro obrigatório ausente: " + nome + ".");
        }
        return v;
    }

    static int optInt(Map<String, String> params, String nome, int padrao) {
        String v = params.get(nome);
        if (v == null || v.isEmpty()) {
            return padrao;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new BadRequest("Parâmetro " + nome + " inválido: " + v + " (esperado um inteiro).");
        }
    }

    static double optDouble(Map<String, String> params, String nome, double padrao) {
        String v = params.get(nome);
        if (v == null || v.isEmpty()) {
            return padrao;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new BadRequest("Parâmetro " + nome + " inválido: " + v + " (esperado um número).");
        }
    }

    static int validN(Map<String, String> params, int padrao) {
        int n = optInt(params, "n", padrao);
        if (n < 3) {
            throw new BadRequest("Parâmetro n inválido: " + n + " (mínimo 3).");
        }
        return n;
    }

    static int validPassos(Map<String, String> params, int padrao) {
        int p = optInt(params, "passos", padrao);
        if (p < 0) {
            throw new BadRequest("Parâmetro passos inválido: " + p + " (mínimo 0).");
        }
        return p;
    }

    static void send(HttpExchange ex, int codigo, String contentType, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Base para os handlers: só GET; erros viram 400/405. */
    abstract static class BaseHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            try {
                if (!"GET".equals(ex.getRequestMethod())) {
                    send(ex, 405, "text/plain; charset=UTF-8",
                        "Método não permitido: só GET é aceito.\n");
                    return;
                }
                handleGet(ex);
            } catch (BadRequest e) {
                send(ex, 400, "text/plain; charset=UTF-8", "Requisição inválida: " + e.getMessage() + "\n");
            } catch (IllegalArgumentException e) {
                send(ex, 400, "text/plain; charset=UTF-8", "Requisição inválida: " + e.getMessage() + "\n");
            }
        }

        abstract void handleGet(HttpExchange ex) throws IOException;
    }

    // ---------- página inicial ----------

    static class RootHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            String caminho = ex.getRequestURI().getPath();
            if (!"/".equals(caminho)) {
                send(ex, 404, "text/plain; charset=UTF-8", "Rota desconhecida: " + caminho + "\n");
                return;
            }
            send(ex, 200, "text/html; charset=UTF-8", paginaHtml());
        }
    }

    static String paginaHtml() {
        return "<!DOCTYPE html>\n<html lang=\"pt-BR\">\n<head>\n<meta charset=\"utf-8\">\n"
            + "<title>ARA 325 — Equações diferenciais parciais</title>\n</head>\n<body>\n"
            + "<h1>ARA 325 — Equações diferenciais parciais</h1>\n"
            + "<p><em>O futuro de cada ponto depende dos vizinhos.</em></p>\n"
            + "<p>Agente de EDPs pelo método das diferenças finitas, em Java 17 puro.</p>\n"
            + "<h2>As quatro equações</h2>\n<ul>\n"
            + "<li><b>Calor:</b> u<sub>t</sub> = α·u<sub>xx</sub> — o calor se espalha de ponto a ponto. "
            + "Esquema explícito, estável se r = α·dt/dx² ≤ 1/2.</li>\n"
            + "<li><b>Onda:</b> u<sub>tt</sub> = c²·u<sub>xx</sub> — a corda vibra e o pulso reflete nas bordas. "
            + "Estável se C = c·dt/dx ≤ 1 (condição CFL).</li>\n"
            + "<li><b>Laplace:</b> ∇²u = 0 — o equilíbrio: cada ponto é a média dos vizinhos. "
            + "Resolvido por Jacobi, Gauss-Seidel ou SOR.</li>\n"
            + "<li><b>Poisson:</b> ∇²u = −s — Laplace com fonte: o campo tem um pico no centro da fonte.</li>\n"
            + "</ul>\n<h2>API</h2>\n<ul>\n"
            + "<li><a href=\"/api/calor?sinal=seno&amp;n=50&amp;passos=100&amp;r=0.4\">/api/calor?sinal=seno&amp;n=50&amp;passos=100&amp;r=0.4</a> — perfil do calor 1D em JSON, com solução exata.</li>\n"
            + "<li><a href=\"/api/calor.svg?sinal=gaussiano&amp;n=50&amp;passos=100&amp;r=0.4\">/api/calor.svg?sinal=gaussiano</a> — SVG do perfil de temperatura.</li>\n"
            + "<li><a href=\"/api/calor2d.svg?n=30&amp;passos=200\">/api/calor2d.svg?n=30&amp;passos=200</a> — SVG do mapa de calor 2D.</li>\n"
            + "<li><a href=\"/api/onda?modo=seno&amp;n=50&amp;passos=100\">/api/onda?modo=seno</a> — corda em JSON.</li>\n"
            + "<li><a href=\"/api/onda.svg?modo=pulso&amp;n=50&amp;passos=100\">/api/onda.svg?modo=pulso</a> — SVG da corda.</li>\n"
            + "<li><a href=\"/api/laplace?n=20&amp;metodo=sor\">/api/laplace?n=20&amp;metodo=sor</a> — Laplace em JSON.</li>\n"
            + "<li><a href=\"/api/laplace.svg?n=20&amp;metodo=sor\">/api/laplace.svg?n=20&amp;metodo=sor</a> — SVG do campo de Laplace.</li>\n"
            + "<li><a href=\"/api/poisson?fonte=centro\">/api/poisson?fonte=centro</a> — Poisson em JSON.</li>\n"
            + "</ul>\n<p>Feito por <b>allyxzs</b> — ARA 325 1.0.0.</p>\n</body>\n</html>\n";
    }

    // ---------- calor ----------

    static class CalorHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            String sinal = required(p, "sinal");
            int n = validN(p, 50);
            int passos = validPassos(p, 100);
            double r = optDouble(p, "r", 0.4);
            Heat1D h = new Heat1D(n, r, sinal, "dirichlet");
            h.run(passos);
            send(ex, 200, "application/json; charset=UTF-8", Json.calor(h, sinal));
        }
    }

    static class CalorSvgHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            String sinal = required(p, "sinal");
            int n = validN(p, 50);
            int passos = validPassos(p, 100);
            double r = optDouble(p, "r", 0.4);
            String contorno = p.getOrDefault("contorno", "dirichlet");
            Heat1D h = new Heat1D(n, r, sinal, contorno);
            h.run(passos);
            double[] x = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = h.x(i);
            }
            send(ex, 200, "image/svg+xml; charset=UTF-8",
                Svg.profile(x, h.getU(), "Calor 1D — " + sinal + " (t = "
                    + String.format(java.util.Locale.US, "%.3f", h.getT()) + ")"));
        }
    }

    static class Calor2dSvgHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            int n = validN(p, 30);
            int passos = validPassos(p, 200);
            double r = optDouble(p, "r", 0.2);
            Heat2D h = new Heat2D(n, r);
            h.run(passos);
            send(ex, 200, "image/svg+xml; charset=UTF-8",
                Svg.heatmap(h.getGrid(), "Calor 2D — ponto quente (t = "
                    + String.format(java.util.Locale.US, "%.3f", h.getT()) + ")"));
        }
    }

    // ---------- onda ----------

    static class OndaHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            String modo = required(p, "modo");
            int n = validN(p, 50);
            int passos = validPassos(p, 100);
            double c = optDouble(p, "c", 1.0);
            double cfl = optDouble(p, "cfl", 1.0);
            String contorno = p.getOrDefault("contorno", "fixo");
            Wave1D w = new Wave1D(n, c, cfl, modo, contorno);
            w.run(passos);
            send(ex, 200, "application/json; charset=UTF-8", Json.onda(w, modo));
        }
    }

    static class OndaSvgHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            String modo = required(p, "modo");
            int n = validN(p, 50);
            int passos = validPassos(p, 100);
            double c = optDouble(p, "c", 1.0);
            double cfl = optDouble(p, "cfl", 1.0);
            String contorno = p.getOrDefault("contorno", "fixo");
            Wave1D w = new Wave1D(n, c, cfl, modo, contorno);
            w.run(passos);
            double[] x = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = w.x(i);
            }
            send(ex, 200, "image/svg+xml; charset=UTF-8",
                Svg.profile(x, w.getU(), "Onda 1D — " + modo + " (t = "
                    + String.format(java.util.Locale.US, "%.3f", w.getT()) + ")"));
        }
    }

    // ---------- Laplace e Poisson ----------

    static class LaplaceHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            int n = validN(p, 20);
            String metodo = p.getOrDefault("metodo", "sor");
            double tol = optDouble(p, "tol", 1e-6);
            int maxiter = optInt(p, "maxiter", 10000);
            Laplace l = new Laplace(n, metodo, tol, maxiter);
            l.solve();
            send(ex, 200, "application/json; charset=UTF-8", Json.laplace(l));
        }
    }

    static class LaplaceSvgHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            int n = validN(p, 20);
            String metodo = p.getOrDefault("metodo", "sor");
            double tol = optDouble(p, "tol", 1e-6);
            int maxiter = optInt(p, "maxiter", 10000);
            Laplace l = new Laplace(n, metodo, tol, maxiter);
            l.solve();
            send(ex, 200, "image/svg+xml; charset=UTF-8",
                Svg.heatmap(l.getGrid(), "Laplace — topo sin(πx), método " + metodo));
        }
    }

    static class PoissonHandler extends BaseHandler {
        @Override
        void handleGet(HttpExchange ex) throws IOException {
            Map<String, String> p = query(ex.getRequestURI().getRawQuery());
            String fonte = required(p, "fonte");
            int n = validN(p, 20);
            double tol = optDouble(p, "tol", 1e-6);
            int maxiter = optInt(p, "maxiter", 10000);
            Poisson s = new Poisson(n, fonte, tol, maxiter);
            s.solve();
            send(ex, 200, "application/json; charset=UTF-8", Json.poisson(s));
        }
    }
}
