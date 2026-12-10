package org.bitwisemadness.infinitedungeon.dialogue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * A dialogue the serving produced: a shopkeeper's speaker name, the theme, and
 * the lines to show. The game-side shape of the dialogue content kind - the
 * same JSON the ahead-of-time export ships and the live endpoint returns, so a
 * dialogue from either producer reads identically. Malformed input throws a
 * {@link com.google.gson.JsonParseException}-backed {@link IllegalArgumentException}.
 */
public record Dialogue(String speaker, String theme, List<String> lines) {

    public Dialogue {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    /** Parses a dialogue, rejecting malformed JSON loudly. */
    public static Dialogue parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonElement speaker = root.get("speaker");
        JsonElement theme = root.get("theme");
        if (speaker == null || theme == null) {
            throw new IllegalArgumentException("a dialogue needs a speaker and a theme");
        }
        List<String> lines = new ArrayList<>();
        if (root.has("lines") && root.get("lines").isJsonArray()) {
            for (JsonElement line : root.getAsJsonArray("lines")) {
                lines.add(line.getAsString());
            }
        }
        return new Dialogue(speaker.getAsString(), theme.getAsString(), lines);
    }
}
