package org.bitwisemadness.infinitedungeon.rooms;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses the serving stack's palette-compressed room JSON into a
 * {@link RoomLayout}: the ids once in a palette, each block a
 * {@code [x, y, z, paletteIndex]} entry - the same shape the reference
 * architecture serialises, so an ahead-of-time or live room the serving
 * produced loads here unchanged. Malformed input throws a
 * {@link com.google.gson.JsonParseException}-backed {@link IllegalArgumentException}
 * naming the offender - the consumer never fabricates a room.
 */
public final class RoomLayoutParser {

    private RoomLayoutParser() {
    }

    public static RoomLayout parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        int width = required(root, "w");
        int height = required(root, "h");
        int depth = required(root, "d");
        if (width < 1 || height < 1 || depth < 1) {
            throw new IllegalArgumentException("room dimensions must be positive");
        }
        JsonArray paletteJson = root.has("palette") ? root.getAsJsonArray("palette") : new JsonArray();
        List<String> palette = new ArrayList<>(paletteJson.size());
        for (JsonElement id : paletteJson) {
            palette.add(id.getAsString());
        }
        if (palette.isEmpty()) {
            throw new IllegalArgumentException("a room layout needs a palette");
        }
        JsonArray blocksJson = root.has("blocks") ? root.getAsJsonArray("blocks") : new JsonArray();
        List<RoomLayout.Block> blocks = new ArrayList<>(blocksJson.size());
        for (JsonElement element : blocksJson) {
            JsonArray entry = element.getAsJsonArray();
            if (entry.size() < 4) {
                throw new IllegalArgumentException("a block needs [x, y, z, paletteIndex]");
            }
            int index = entry.get(3).getAsInt();
            if (index < 0 || index >= palette.size()) {
                throw new IllegalArgumentException("a block's palette index is out of range: " + index);
            }
            blocks.add(new RoomLayout.Block(
                    entry.get(0).getAsInt(),
                    entry.get(1).getAsInt(),
                    entry.get(2).getAsInt(),
                    palette.get(index)));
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
