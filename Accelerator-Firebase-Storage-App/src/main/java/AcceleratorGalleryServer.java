import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;

public final class AcceleratorGalleryServer {
    private static final Path ROOT = Path.of("").toAbsolutePath().normalize();
    private static final Map<String, String> STATIC_FILES = Map.of(
            "/", "index.html",
            "/index.html", "index.html",
            "/styles.css", "styles.css",
            "/app.js", "app.js"
    );
    private static final Map<String, String> API_FILES = Map.of(
            "/api/gallery", "data/gallery.json"
    );

    private AcceleratorGalleryServer() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", AcceleratorGalleryServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.start();
        System.out.printf("Accelerator Gallery (web prototype) is running at http://localhost:%d%n", port);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        if ("GET".equals(method)) {
            if ("/api/health".equals(path)) {
                send(exchange, 200, "application/json; charset=utf-8", "{\"status\":\"ok\"}");
                return;
            }
            String apiFile = API_FILES.get(path);
            if (apiFile != null) {
                Path data = ROOT.resolve(apiFile).normalize();
                if (!data.startsWith(ROOT) || !Files.isRegularFile(data)) {
                    send(exchange, 500, "application/json; charset=utf-8",
                            "{\"error\":\"Demo gallery data is unavailable.\"}");
                    return;
                }
                send(exchange, 200, "application/json; charset=utf-8",
                        Files.readString(data, StandardCharsets.UTF_8));
                return;
            }
        }
        if (!"GET".equals(method)) {
            send(exchange, 405, "application/json; charset=utf-8",
                    "{\"error\":\"Only GET requests are supported.\"}");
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
        send(exchange, 200, contentType, Files.readString(file, StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}
