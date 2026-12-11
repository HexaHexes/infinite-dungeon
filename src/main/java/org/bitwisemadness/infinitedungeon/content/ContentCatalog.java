package org.bitwisemadness.infinitedungeon.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The game's view of the export's content catalog: the version and the per-item
 * metadata (kind, hash, producer) the serving wrote beside the content. It is
 * the metadata half of a content store - the game can see what it holds and what
 * produced it - and the seed for hash-keyed reconciliation with the serving. A
 * missing or malformed catalog yields an empty one, never a crash.
 */
public record ContentCatalog(String version, List<Record> records) {

    /** One catalogued item: its id, kind, content version, hash, and producer. */
    public record Record(String id, String kind, String version, String hash, String producer) {
    }

    private static final ResourceLocation RESOURCE =
            ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, "content_catalog.json");

    public ContentCatalog {
        records = records == null ? List.of() : List.copyOf(records);
    }

    /** Reads the catalog the export shipped, or an empty one when absent. */
    public static ContentCatalog load(ServerLevelAccessor level) {
        var manager = level.getLevel().getServer().getResourceManager();
        var resource = manager.getResource(RESOURCE);
        if (resource.isEmpty()) {
            return new ContentCatalog("", List.of());
        }
        try (var input = resource.get().open()) {
            return parse(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            return new ContentCatalog("", List.of());
        }
    }

    static ContentCatalog parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        String version = text(root, "version");
        List<Record> records = new ArrayList<>();
        if (root.has("records") && root.get("records").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("records")) {
                JsonObject item = element.getAsJsonObject();
                records.add(new Record(text(item, "id"), text(item, "kind"), text(item, "version"),
                        text(item, "hash"), text(item, "producer")));
            }
        }
        return new ContentCatalog(version, records);
    }

    private static String text(JsonObject object, String field) {
        JsonElement value = object.get(field);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }

    /** The record for an id, or empty when the catalog does not list it. */
    public Optional<Record> record(String id) {
        return records.stream().filter(record -> record.id().equals(id)).findFirst();
    }

    /** The records for a kind. */
    public List<Record> byKind(String kind) {
        return records.stream().filter(record -> record.kind().equals(kind)).toList();
    }
}
