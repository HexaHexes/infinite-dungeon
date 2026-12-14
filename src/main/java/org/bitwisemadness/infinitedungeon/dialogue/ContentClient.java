package org.bitwisemadness.infinitedungeon.dialogue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import org.bitwisemadness.infinitedungeon.content.HttpBody;

/**
 * The live content client: fetches any content kind from the serving's
 * {@code /v1/content/generate} and returns the kind's assembled payload (for a
 * dialogue, the {@link Dialogue} JSON). The dialogue's live half, it mirrors
 * the room client; any failure (absent endpoint, non-200, malformed body) yields
 * empty so the caller falls back to the export or its own defaults.
 */
public final class ContentClient {

    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    private ContentClient() {
    }

    /** Fetches the content payload for the kind, or empty on any failure. */
    public static Optional<String> fetch(String baseUrl, String kind, String theme, int depth) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return Optional.empty();
        }
        JsonObject body = new JsonObject();
        body.addProperty("kind", kind);
        body.addProperty("theme", theme);
        body.addProperty("depth", depth);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(stripTrailingSlash(baseUrl) + "/v1/content/generate"))
                .header("Content-Type", "application/json")
                .header("Accept-Encoding", "gzip")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();
        try {
            HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                return Optional.empty();
            }
            JsonObject root = JsonParser.parseString(HttpBody.decode(response)).getAsJsonObject();
            var content = root.get("content");
            return content == null || content.isJsonNull() ? Optional.empty() : Optional.of(content.getAsString());
        } catch (java.io.IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
