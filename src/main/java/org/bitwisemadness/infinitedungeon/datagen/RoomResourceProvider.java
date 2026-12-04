package org.bitwisemadness.infinitedungeon.datagen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;
import org.bitwisemadness.infinitedungeon.rooms.RoomIndex;

/**
 * The ahead-of-time room resources the game imports: the fixed fallback room
 * and a small exported set in the content-bridge format
 * ({@code rooms/<kind>/<theme>-<depth>-<n>.json}) so the multi-room index has
 * content for the depths it names. The real export (the serving's
 * {@code ExportMain} over a manifest) replaces these samples; the shape is
 * identical, so an exported room drops in unchanged.
 */
final class RoomResourceProvider implements DataProvider {

    private static final String STONE_BRICKS = "minecraft:stone_bricks";
    private static final String DECOR = "minecraft:chiseled_stone_bricks";
    private static final String HAZARD = "minecraft:magma_block";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** One authored room: its resource id and the shell it builds. */
    private record Room(ResourceLocation id, int width, int height, int depth, boolean hazardous) {
    }

    private static final List<Room> ROOMS = List.of(
            new Room(roomId("fallback_hall"), 7, 5, 7, false),
            new Room(RoomIndex.resourceId("dungeon-chamber", "stone", 2, 1), 7, 5, 7, false),
            new Room(RoomIndex.resourceId("dungeon-chamber", "stone", 2, 2), 7, 6, 7, false),
            new Room(RoomIndex.resourceId("dungeon-gauntlet", "crimson", 7, 1), 7, 5, 7, true));

    private final PackOutput.PathProvider rooms;

    RoomResourceProvider(PackOutput output) {
        this.rooms = output.createPathProvider(PackOutput.Target.DATA_PACK, "rooms");
    }

    private static ResourceLocation roomId(String name) {
        return ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, name);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        CompletableFuture<?>[] writes = ROOMS.stream()
                .map(room -> writeRoom(cache, room))
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(writes);
    }

    private CompletableFuture<?> writeRoom(CachedOutput cache, Room room) {
        JsonObject root = new JsonObject();
        root.addProperty("width", room.width());
        root.addProperty("height", room.height());
        root.addProperty("depth", room.depth());
        JsonArray blocks = new JsonArray();
        for (int y = 0; y < room.height(); y++) {
            for (int x = 0; x < room.width(); x++) {
                for (int z = 0; z < room.depth(); z++) {
                    String id = stateAt(room, x, y, z);
                    if (id == null) {
                        continue;
                    }
                    JsonObject block = new JsonObject();
                    block.addProperty("x", x);
                    block.addProperty("y", y);
                    block.addProperty("z", z);
                    block.addProperty("block", id);
                    blocks.add(block);
                }
            }
        }
        root.add("blocks", blocks);
        byte[] bytes = GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
        return CompletableFuture.runAsync(() -> {
            try {
                // The provided path provider already carries the "rooms" subtree
                // and appends ".json"; strip both from the export's resource id.
                String path = room.id().getPath();
                if (path.startsWith("rooms/")) {
                    path = path.substring("rooms/".length());
                }
                if (path.endsWith(".json")) {
                    path = path.substring(0, path.length() - ".json".length());
                }
                ResourceLocation exportId = ResourceLocation.fromNamespaceAndPath(
                        room.id().getNamespace(), path);
                cache.writeIfNeeded(this.rooms.json(exportId), bytes,
                        com.google.common.hash.Hashing.sha256().hashBytes(bytes));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
    }

    /** The sample room: a stone-brick shell with a south doorway and pillars. */
    private static String stateAt(Room room, int x, int y, int z) {
        if (y == 0) {
            return room.hazardous() && x > 0 && x < room.width() - 1 && z > 0 && z < room.depth() - 1
                    ? HAZARD : STONE_BRICKS; // floor (hazarded interior)
        }
        if (y == room.height() - 1) {
            return STONE_BRICKS; // ceiling
        }
        boolean perimeter = x == 0 || x == room.width() - 1 || z == 0 || z == room.depth() - 1;
        if (perimeter) {
            boolean doorway = z == room.depth() - 1 && x == room.width() / 2;
            return doorway ? null : STONE_BRICKS;
        }
        if ((x == 2 || x == room.width() - 3) && (z == 2 || z == room.depth() - 3)) {
            return STONE_BRICKS; // interior pillars
        }
        if (x == room.width() / 2 && z == room.depth() / 2) {
            return DECOR; // the decorated centre
        }
        return null;
    }

    @Override
    public String getName() {
        return "Room resources";
    }
}
