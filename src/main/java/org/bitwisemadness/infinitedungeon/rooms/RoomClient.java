package org.bitwisemadness.infinitedungeon.rooms;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.content.HttpBody;

/**
 * The live room client: the real-time half of the content bridge on the game
 * side. Fetches a room from the serving's {@code /v1/rooms/generate} and
 * returns the assembled {@link RoomLayout} the response carries - the same
 * shape the ahead-of-time export ships, so a live room places exactly as an
 * exported one. Any failure (absent endpoint, non-200, malformed body) yields
 * empty; the caller falls back to the export or its own shell, never crashing
 * the generation.
 *
 * <p>The fetch is blocking; a caller that must not stall generation runs it off
 * the server thread and schedules the {@link RoomPlacement} on it. The command
 * and the asynchronous venue wiring are the follow-ups.</p>
 */
public final class RoomClient {

    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    private RoomClient() {
    }

    /** Fetches the room for the request from the serving at {@code baseUrl}. */
    public static Optional<RoomLayout> fetch(String baseUrl, String kind, String theme, int depth) {
        return fetch(baseUrl, kind, theme, depth, 0, 0, 0);
    }

    /**
     * Fetches the room, asking the serving to keep it within the venue bounds so
     * the live room fits the slot it is placed in (the serving enforces the
     * limits, not just the prompt).
     */
    public static Optional<RoomLayout> fetch(String baseUrl, String kind, String theme, int depth,
                                             int maxWidth, int maxHeight, int maxDepth) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return Optional.empty();
        }
        JsonObject body = new JsonObject();
        body.addProperty("kind", kind);
        body.addProperty("theme", theme);
        body.addProperty("depth", depth);
        if (maxWidth > 0) {
            body.addProperty("maxWidth", maxWidth);
        }
        if (maxHeight > 0) {
            body.addProperty("maxHeight", maxHeight);
        }
        if (maxDepth > 0) {
            body.addProperty("maxDepth", maxDepth);
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(stripTrailingSlash(baseUrl) + "/v1/rooms/generate"))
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
            JsonElement layout = root.get("layout");
            if (layout == null || !layout.isJsonObject()) {
                return Optional.empty();
            }
            return Optional.of(RoomLayoutParser.parse(layout.toString()));
        } catch (java.io.IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Fetches and places the room at the origin; true when one was placed. */
    public static boolean fetchAndPlace(ServerLevelAccessor level, BlockPos origin,
                                        String baseUrl, String kind, String theme, int depth) {
        Optional<RoomLayout> room = fetch(baseUrl, kind, theme, depth);
        room.ifPresent(layout -> RoomPlacement.place(level, origin, layout));
        return room.isPresent();
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
