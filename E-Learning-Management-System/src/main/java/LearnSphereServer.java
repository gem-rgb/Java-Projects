import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * LearnSphere demo server — a single-file Java 17 HTTP server.
 *
 * Serves the static web prototype (index.html, styles.css, app.js) from the
 * project root and exposes a small JSON API backed by data/*.json demo data.
 * Uses only the JDK (jdk.httpserver); no frameworks or external dependencies.
 *
 * Run:  java --add-modules jdk.httpserver src/main/java/LearnSphereServer.java
 * Env:  PORT (default 8080)
 */
public final class LearnSphereServer {
    private static final Path ROOT = Path.of("").toAbsolutePath().normalize();
    private static final Map<String, String> STATIC_FILES = Map.of(
            "/", "index.html",
            "/index.html", "index.html",
            "/styles.css", "styles.css",
            "/app.js", "app.js"
    );

    private LearnSphereServer() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", LearnSphereServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.start();
        System.out.printf("LearnSphere is running at http://localhost:%d%n", port);
        System.out.println("Static files and /api/* are served from " + ROOT);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if ("GET".equals(method) && "/api/health".equals(path)) {
            send(exchange, 200, "application/json; charset=utf-8", "{\"status\":\"ok\"}");
            return;
        }
        if ("GET".equals(method) && "/api/courses".equals(path)) {
            sendJsonFile(exchange, "data/courses.json");
            return;
        }
        if ("GET".equals(method) && "/api/categories".equals(path)) {
            sendJsonFile(exchange, "data/categories.json");
            return;
        }
        if (!"GET".equals(method)) {
            send(exchange, 405, "application/json; charset=utf-8",
                    "{\"error\":\"Method not allowed.\"}");
            return;
        }

        String fileName = STATIC_FILES.get(path);
        if (fileName == null) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        Path file = ROOT.resolve(fileName).normalize();
        if (!file.startsWith(ROOT) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        String contentType = fileName.endsWith(".css") ? "text/css; charset=utf-8"
                : fileName.endsWith(".js") ? "text/javascript; charset=utf-8"
                : "text/html; charset=utf-8";
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");
        exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
        exchange.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self'; img-src 'self' data:");
        send(exchange, 200, contentType, Files.readString(file, StandardCharsets.UTF_8));
    }

    private static void sendJsonFile(HttpExchange exchange, String relativePath) throws IOException {
        Path data = ROOT.resolve(relativePath).normalize();
        if (!data.startsWith(ROOT) || !Files.isRegularFile(data)) {
            send(exchange, 500, "application/json; charset=utf-8",
                    "{\"error\":\"Demo data is unavailable.\"}");
            return;
        }
        send(exchange, 200, "application/json; charset=utf-8",
                Files.readString(data, StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}
