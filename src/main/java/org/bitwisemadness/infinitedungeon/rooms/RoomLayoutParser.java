package org.bitwisemadness.infinitedungeon.rooms;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses the serving stack's room JSON into a {@link RoomLayout}: the same
 * shape the reference architecture serialises, so an ahead-of-time room the
 * serving produced loads here unchanged. Malformed input throws a
 * {@link com.google.gson.JsonParseException}-backed {@link IllegalArgumentException}
 * naming the offender - the consumer never fabricates a room.
 */
public final class RoomLayoutParser {

    private RoomLayoutParser() {
    }

    public static RoomLayout parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        int width = required(root, "width");
        int height = required(root, "height");
        int depth = required(root, "depth");
        JsonArray blocksJson = root.has("blocks") ? root.getAsJsonArray("blocks") : new JsonArray();
        List<RoomLayout.Block> blocks = new ArrayList<>(blocksJson.size());
        for (JsonElement element : blocksJson) {
            JsonObject block = element.getAsJsonObject();
            blocks.add(new RoomLayout.Block(
                    required(block, "x"),
                    required(block, "y"),
                    required(block, "z"),
                    block.get("block").getAsString()));
        }
        return new RoomLayout(width, height, depth, blocks);
    }

    private static int required(JsonObject object, String field) {
        JsonElement value = object.get(field);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("a room layout needs a numeric '" + field + "'");
        }
        return value.getAsInt();
    }
}
