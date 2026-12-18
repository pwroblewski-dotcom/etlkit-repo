package etlkit;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.logging.Logger;

/** Audit trail for ETL operations, required by compliance. */
public final class Audit {
    private static final Logger log = Logger.getLogger("etlkit");

    private Audit() {
    }

    /**
     * Sends an audit event to the compliance service and waits for it to be acknowledged.
     * No-op when no audit URL is configured (local runs, tests).
     */
    public static void event(String action, Map<String, ?> details) {
        String url = EtlConfig.auditUrl();
        if (url == null) {
            log.fine("audit disabled, skipping " + action);
            return;
        }
        try {
            HttpClient client = HttpClient.newHttpClient();
            String body = new ObjectMapper().writeValueAsString(
                    Map.of("action", action, "details", details, "ts", Instant.now().toString()));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                throw new IllegalStateException("audit service returned " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("audit interrupted", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("audit failed", e);
        }
    }
}
