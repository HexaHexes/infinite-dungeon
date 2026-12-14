package org.bitwisemadness.infinitedungeon.content;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Reads the serving's content catalog: the read half of the reconciliation.
 * Fetches {@code GET /v1/content/catalog} and parses it into the same
 * {@link ContentCatalog} the game reads from its own export, so the game can
 * compare the serving's current content against its local store by hash and pull
 * only what changed. Any failure yields empty - the game keeps its local content
 * and retries later, never crashing.
 */
public final class ContentCatalogClient {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    private ContentCatalogClient() {
    }

    /** Fetches the serving's catalog at {@code baseUrl}, or empty on any failure. */
    public static Optional<ContentCatalog> fetch(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return Optional.empty();
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(stripTrailingSlash(baseUrl) + "/v1/content/catalog"))
                .header("Accept", "application/json")
                .header("Accept-Encoding", "gzip")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                return Optional.empty();
            }
            return Optional.of(ContentCatalog.parse(HttpBody.decode(response)));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
