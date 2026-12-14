import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public final class CloudScopeServer {
    private static final Path ROOT = Path.of("").toAbsolutePath().normalize();
    private static final Path PUBLIC_DIR = ROOT.resolve("public").normalize();
    private static final Map<String, String> STATIC_FILES = Map.of(
            "/", "index.html",
            "/index.html", "index.html",
            "/styles.css", "styles.css",
            "/app.js", "app.js"
    );

    private CloudScopeServer() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", CloudScopeServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.start();
        System.out.printf("CloudScope is running at http://localhost:%d%n", port);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!"GET".equals(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Only GET requests are supported.\"}");
            return;
        }
        if ("/api/health".equals(path)) {
            sendJson(exchange, 200, "{\"status\":\"ok\"}");
            return;
        }
        if ("/api/costs".equals(path)) {
            try {
                Map<String, String> query = queryParams(exchange.getRequestURI().getRawQuery());
                String provider = query.getOrDefault("provider",
                        System.getenv().getOrDefault("COST_PROVIDER", "mock"));
                String month = query.getOrDefault("month", currentMonth());
                validateMonth(month);
                sendJson(exchange, 200, costReport(provider, month));
            } catch (IllegalArgumentException error) {
                sendJson(exchange, 400, "{\"error\":\"" + jsonEscape(error.getMessage()) + "\"}");
            } catch (Exception error) {
                System.err.println("Cost report failed: " + error.getMessage());
                sendJson(exchange, 503,
                        "{\"error\":\"Cost data is unavailable. Check the provider configuration.\"}");
            }
            return;
        }

        String fileName = STATIC_FILES.get(path);
        if (fileName == null) {
            sendJson(exchange, 404, "{\"error\":\"Not found.\"}");
            return;
        }
        Path file = PUBLIC_DIR.resolve(fileName).normalize();
        if (!file.startsWith(PUBLIC_DIR) || !Files.isRegularFile(file)) {
            sendJson(exchange, 404, "{\"error\":\"Not found.\"}");
            return;
        }
        String contentType = fileName.endsWith(".css") ? "text/css; charset=utf-8"
                : fileName.endsWith(".js") ? "text/javascript; charset=utf-8"
                : "text/html; charset=utf-8";
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'self'; style-src 'self'; script-src 'self'; connect-src 'self'; img-src 'self' data:");
        send(exchange, 200, contentType, Files.readString(file, StandardCharsets.UTF_8));
    }

    private static String costReport(String provider, String month) throws IOException {
        return switch (provider) {
            case "mock" -> mockReport(month);
            case "file" -> fileReport(month);
            default -> throw new IllegalArgumentException("provider must be mock or file");
        };
    }

    private static String mockReport(String month) {
        return "{"
                + "\"provider\":\"mock\",\"period\":\"" + month + "\",\"currency\":\"USD\","
                + "\"total\":114.35,"
                + "\"services\":["
                + "{\"name\":\"Compute\",\"amount\":84.2},"
                + "{\"name\":\"Object storage\",\"amount\":18.4},"
                + "{\"name\":\"Networking\",\"amount\":11.75}],"
                + "\"source\":\"Sample data\",\"isSample\":true,"
                + "\"generatedAt\":\"" + java.time.Instant.now() + "\"}";
    }

    private static String fileReport(String month) throws IOException {
        String configured = System.getenv("COST_REPORT_FILE");
        if (configured == null || configured.isBlank()) {
            throw new IllegalStateException("COST_REPORT_FILE is not configured");
        }
        Path reportFile = Path.of(configured).toAbsolutePath().normalize();
        if (!Files.isRegularFile(reportFile)) {
            throw new IllegalStateException("Cost report file not found: " + reportFile);
        }
        String json = Files.readString(reportFile, StandardCharsets.UTF_8).trim();
        if (!(json.startsWith("{") || json.startsWith("["))) {
            throw new IllegalStateException("Cost report file must contain a JSON object or array");
        }
        // The file supplies the services array; normalize the envelope fields.
        String services = extractServices(json);
        double total = sumAmounts(services);
        String currency = extractCurrency(json);
        String source = "Local cost export (" + reportFile.getFileName() + ")";
        return "{"
                + "\"provider\":\"file\",\"period\":\"" + month + "\",\"currency\":\""
                + jsonEscape(currency) + "\",\"total\":" + total + ","
                + "\"services\":" + services + ","
                + "\"source\":\"" + jsonEscape(source) + "\",\"isSample\":false,"
                + "\"generatedAt\":\"" + java.time.Instant.now() + "\"}";
    }

    private static String extractServices(String json) {
        // Accept {"services":[...]} or a bare [{...}] array. Entries may use
        // "name" or "service" for the label and "amount"/"cost" for the value.
        int start = json.indexOf('[');
        if (start < 0) {
            throw new IllegalStateException("Cost report file has no services array");
        }
        int depth = 0;
        int end = -1;
        boolean inString = false;
        boolean escape = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escape) { escape = false; continue; }
            if (c == '\\' && inString) { escape = true; continue; }
            if (c == '"') { inString = !inString; continue; }
            if (inString) continue;
            if (c == '[') depth++;
            if (c == ']' && --depth == 0) { end = i; break; }
        }
        if (end < 0) {
            throw new IllegalStateException("Cost report file has an unclosed services array");
        }
        String raw = json.substring(start, end + 1);
        List<String> normalized = new java.util.ArrayList<>();
        // Split top-level objects inside the array.
        int d = 0;
        boolean s = false;
        boolean e = false;
        int objStart = -1;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (e) { e = false; continue; }
            if (c == '\\' && s) { e = true; continue; }
            if (c == '"') { s = !s; continue; }
            if (s) continue;
            if (c == '{') { if (d == 1) objStart = i; d++; }
            else if (c == '}') {
                d--;
                if (d == 1 && objStart >= 0) {
                    normalized.add(normalizeService(raw.substring(objStart, i + 1)));
                    objStart = -1;
                }
            } else if (c == '[') d++;
            else if (c == ']') d--;
        }
        if (normalized.isEmpty()) {
            throw new IllegalStateException("Cost report file contains no services");
        }
        normalized.sort((a, b) -> Double.compare(amountOf(b), amountOf(a)));
        return "[" + String.join(",", normalized) + "]";
    }

    private static String normalizeService(String objectJson) {
        String name = firstStringField(objectJson, "name", "service", "serviceName", "description");
        double amount = firstNumberField(objectJson, "amount", "cost", "total", "value");
        return "{\"name\":\"" + jsonEscape(name == null ? "Uncategorized" : name)
                + "\",\"amount\":" + round2(amount) + "}";
    }

    private static double amountOf(String normalizedServiceJson) {
        int i = normalizedServiceJson.indexOf("\"amount\":");
        if (i < 0) return 0;
        int j = i + 9;
        int k = j;
        while (k < normalizedServiceJson.length()
                && "+-0123456789.eE".indexOf(normalizedServiceJson.charAt(k)) >= 0) k++;
        try {
            return Double.parseDouble(normalizedServiceJson.substring(j, k));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static double sumAmounts(String servicesJson) {
        double total = 0;
        int idx = 0;
        while ((idx = servicesJson.indexOf("\"amount\":", idx)) >= 0) {
            int j = idx + 9;
            int k = j;
            while (k < servicesJson.length()
                    && "+-0123456789.eE".indexOf(servicesJson.charAt(k)) >= 0) k++;
            try {
                total += Double.parseDouble(servicesJson.substring(j, k));
            } catch (NumberFormatException ignored) {}
            idx = k;
        }
        return round2(total);
    }

    private static String extractCurrency(String json) {
        // Look for a top-level "currency" field before the services array.
        int servicesStart = json.indexOf('[');
        String head = servicesStart >= 0 ? json.substring(0, servicesStart) : json;
        String currency = firstStringField(head, "currency");
        return currency == null ? "USD" : currency;
    }

    private static String firstStringField(String json, String... keys) {
        for (String key : keys) {
            String needle = "\"" + key + "\"";
            int i = json.indexOf(needle);
            if (i < 0) continue;
            int colon = json.indexOf(':', i + needle.length());
            if (colon < 0) continue;
            int q1 = json.indexOf('"', colon + 1);
            if (q1 < 0) continue;
            StringBuilder value = new StringBuilder();
            for (int k = q1 + 1; k < json.length(); k++) {
                char c = json.charAt(k);
                if (c == '\\' && k + 1 < json.length()) {
                    value.append(json.charAt(++k));
                    continue;
                }
                if (c == '"') return value.toString();
                value.append(c);
            }
        }
        return null;
    }

    private static double firstNumberField(String json, String... keys) {
        for (String key : keys) {
            String needle = "\"" + key + "\"";
            int i = json.indexOf(needle);
            if (i < 0) continue;
            int colon = json.indexOf(':', i + needle.length());
            if (colon < 0) continue;
            int j = colon + 1;
            while (j < json.length() && Character.isWhitespace(json.charAt(j))) j++;
            int k = j;
            while (k < json.length()
                    && "+-0123456789.eE".indexOf(json.charAt(k)) >= 0) k++;
            try {
                return Double.parseDouble(json.substring(j, k));
            } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static void validateMonth(String month) {
        try {
            YearMonth.parse(month);
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("month must use YYYY-MM format");
        }
    }

    private static String currentMonth() {
        return java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString().substring(0, 7);
    }

    private static Map<String, String> queryParams(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null) return params;
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            params.put(URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return params;
    }

    private static String jsonEscape(String value) {
        if (value == null) return "";
        StringBuilder out = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }

    private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", body);
    }

    private static void send(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}
