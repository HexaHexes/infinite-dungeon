package org.bitwisemadness.infinitedungeon.datagen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The ahead-of-time room resource (issue: the game-side room consumer): a
 * committed {@code data/infinite_dungeon/rooms/fallback_hall.json} in exactly
 * the shape the serving stack serialises - {@code width}, {@code height},
 * {@code depth}, and {@code blocks} with local coordinates and block ids. The
 * fallback hall loads it and places it; a room the serving produced drops in
 * unchanged. Authoring it here keeps it under the datagen drift gate.
 */
final class RoomResourceProvider implements DataProvider {

    private static final ResourceLocation ROOM_ID =
            ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, "fallback_hall");

    private static final int WIDTH = 7;
    private static final int HEIGHT = 5;
    private static final int DEPTH = 7;

    private static final String STONE_BRICKS = "minecraft:stone_bricks";
    private static final String DECOR = "minecraft:chiseled_stone_bricks";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final PackOutput.PathProvider rooms;

    RoomResourceProvider(PackOutput output) {
        this.rooms = output.createPathProvider(PackOutput.Target.DATA_PACK, "rooms");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        JsonObject root = new JsonObject();
        root.addProperty("width", WIDTH);
        root.addProperty("height", HEIGHT);
        root.addProperty("depth", DEPTH);
        JsonArray blocks = new JsonArray();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    String id = stateAt(x, y, z);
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

        byte[] bytes = GSON.toJson(root).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return CompletableFuture.runAsync(() -> {
            try {
                cache.writeIfNeeded(this.rooms.json(ROOM_ID), bytes,
                        com.google.common.hash.Hashing.sha256().hashBytes(bytes));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
    }

    /**
     * The sample room: a stone-brick shell (floor, ceiling, walls) with a south
     * doorway, four interior pillars, and a decorated centre - the shape the
     * serving's room assembler emits.
     */
    private static String stateAt(int x, int y, int z) {
        if (y == 0 || y == HEIGHT - 1) {
            return STONE_BRICKS; // floor and ceiling
        }
        boolean perimeter = x == 0 || x == WIDTH - 1 || z == 0 || z == DEPTH - 1;
        if (perimeter) {
            boolean doorway = z == DEPTH - 1 && x == WIDTH / 2;
            return doorway ? null : STONE_BRICKS;
        }
        if ((x == 2 || x == WIDTH - 3) && (z == 2 || z == DEPTH - 3)) {
            return STONE_BRICKS; // interior pillars
        }
        if (x == WIDTH / 2 && z == DEPTH / 2) {
            return DECOR; // the decorated centre
        }
        return null;
    }

    @Override
    public String getName() {
        return "Room resources";
    }
}
