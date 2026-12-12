import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

/** Replay a saved JSON input against a local instance. Requires JDK 17+. */
public final class Replay {
    static HttpRequest build(byte[] payload) throws Exception {
        if (payload.length == 0 || payload.length > 131072) {
            throw new IllegalArgumentException("Expected 1 to 131072 bytes");
        }
        String key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(payload));
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/runs"))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", key)
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload)).build();
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--check")) {
            var first = build("[]".getBytes(StandardCharsets.UTF_8));
            var repeat = build("[]".getBytes(StandardCharsets.UTF_8));
            if (!first.headers().equals(repeat.headers()) || !first.method().equals("POST")) {
                throw new AssertionError("Replay contract changed");
            }
            return;
        }
        if (args.length != 1) throw new IllegalArgumentException("Pass a JSON file path");
        try (var input = Files.newInputStream(Path.of(args[0]))) {
            var request = build(input.readNBytes(131073));
            var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
            System.out.println(response.body());
        }
    }
}
