import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public final class CloudScopeSmokeTest {
    private CloudScopeSmokeTest() {}

    public static void main(String[] args) throws Exception {
        int port = ThreadLocalRandom.current().nextInt(35000, 54000);
        ProcessBuilder processBuilder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "--add-modules", "jdk.httpserver", "-cp",
                System.getProperty("java.class.path"), "CloudScopeServer")
                .redirectErrorStream(true);
        processBuilder.environment().put("PORT", Integer.toString(port));
        processBuilder.environment().put("COST_PROVIDER", "mock");
        Process server = processBuilder.start();
        Thread serverThread = new Thread(() -> {
            try (var reader = server.inputReader()) {
                reader.lines().forEach(System.out::println);
            } catch (Exception error) {
                System.err.println("Dashboard process output unavailable: " + error.getMessage());
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        String base = "http://127.0.0.1:" + port;
        try {
            waitUntilReady(server, client, base, port);
            expect(client, "GET", base + "/api/health", 200, "\"status\":\"ok\"");
            expect(client, "GET", base + "/api/costs?provider=mock&month=2025-03",
                    200, "\"isSample\":true");
            expect(client, "GET", base + "/api/costs?provider=unknown", 400, "\"error\"");
            expect(client, "GET", base + "/api/costs?provider=mock&month=2025-13",
                    400, "\"error\"");
            expect(client, "GET", base + "/", 200, "<html");
            expect(client, "GET", base + "/app.js", 200, "loadReport");
            expect(client, "GET", base + "/styles.css", 200, "color-scheme");
            expect(client, "GET", base + "/missing", 404, "Not found");
            expect(client, "POST", base + "/api/health", 405, "error");
            System.out.println("All CloudScope dashboard smoke tests passed.");
        } finally {
            server.destroy();
            if (!server.waitFor(3, TimeUnit.SECONDS)) {
                server.destroyForcibly();
            }
        }
    }

    private static void waitUntilReady(Process server, HttpClient client, String base, int port)
            throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        Throwable lastFailure = null;
        while (System.nanoTime() < deadline) {
            if (!server.isAlive()) {
                throw new IllegalStateException("Dashboard server exited during startup");
            }
            try {
                HttpResponse<String> response = client.send(
                        HttpRequest.newBuilder(URI.create(base + "/api/health"))
                                .timeout(Duration.ofSeconds(2)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return;
                }
            } catch (Exception error) {
                lastFailure = error;
            }
            Thread.sleep(100);
        }
        throw new IllegalStateException("Dashboard did not start on port " + port, lastFailure);
    }

    private static void expect(HttpClient client, String method, String url, int status,
            String bodyText) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(3));
        if (method.equals("POST")) {
            request.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            request.GET();
        }
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != status || !response.body().contains(bodyText)) {
            throw new AssertionError(method + " " + url + " expected "
                    + status + " with `" + bodyText + "`, got "
                    + response.statusCode() + ": " + response.body());
        }
        System.out.println("PASS " + method + " " + url);
    }
}
