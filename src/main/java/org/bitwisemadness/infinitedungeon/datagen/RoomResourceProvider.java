package org.bitwisemadness.infinitedungeon.datagen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The room resources: the fixed fallback venue room, plus the ahead-of-time
 * content the serving exported ({@code room-exports/<kind>/<theme>-<depth>-<n>.json}).
 *
 * <p>This is the bridge's build step: run the serving's
 * {@code ExportMain} over the manifest into {@code room-exports/}, then this
 * datagen imports it into the mod's resources in the exact shape the game
 * reads - so the content the LLM or the algorithm produced ships with the mod,
 * not authored by hand. The export directory is required; a missing one fails
 * loudly rather than shipping stale samples.</p>
 */
final class RoomResourceProvider implements DataProvider {

    private static final String STONE_BRICKS = "minecraft:stone_bricks";
    private static final String DECOR = "minecraft:chiseled_stone_bricks";

    private static final int WIDTH = 7;
    private static final int HEIGHT = 5;
    private static final int DEPTH = 7;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Path EXPORT_ROOT = resolveExportRoot();

    private static final ResourceLocation FALLBACK_HALL =
            ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, "fallback_hall");

    private static final ResourceLocation CATALOG =
            ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, "content_catalog");

    private final PackOutput.PathProvider rooms;
    private final PackOutput.PathProvider dialogues;
    private final PackOutput.PathProvider catalog;

    RoomResourceProvider(PackOutput output) {
        this.rooms = output.createPathProvider(PackOutput.Target.DATA_PACK, "rooms");
        this.dialogues = output.createPathProvider(PackOutput.Target.DATA_PACK, "dialogue");
        this.catalog = output.createPathProvider(PackOutput.Target.DATA_PACK, "");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(writeFixed(cache));
        writes.addAll(importExport(cache));
        writes.add(writeCatalog(cache));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    /** Writes the served export's rooms verbatim into the mod's resources. */
    private List<CompletableFuture<?>> importExport(CachedOutput cache) {
        if (!Files.isDirectory(EXPORT_ROOT)) {
            throw new IllegalStateException("room-exports/ is required - run the serving's ExportMain to produce it");
        }
        List<CompletableFuture<?>> writes = new ArrayList<>();
        try (Stream<Path> files = Files.walk(EXPORT_ROOT)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")
                    && !path.endsWith("catalog.json") && !path.endsWith("schema.json")).toList()) {
                String relative = EXPORT_ROOT.relativize(file).toString().replace('\\', '/');
                String id = relative.substring(0, relative.length() - ".json".length());
                byte[] bytes = Files.readAllBytes(file);
                ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                        InfiniteDungeon.MOD_ID, id);
                PackOutput.PathProvider provider = id.contains("dialogue") ? this.dialogues : this.rooms;
                writes.add(CompletableFuture.runAsync(() -> {
                    try {
                        cache.writeIfNeeded(provider.json(location), bytes,
                                com.google.common.hash.Hashing.sha256().hashBytes(bytes));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                }));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return writes;
    }

    /** Imports the export's content catalog as the data-pack artifact the game reads. */
    private CompletableFuture<?> writeCatalog(CachedOutput cache) {
        Path source = EXPORT_ROOT.resolve("catalog.json");
        if (!Files.isRegularFile(source)) {
            return CompletableFuture.completedFuture(null);
        }
        try {
            byte[] bytes = Files.readAllBytes(source);
            com.google.common.hash.HashCode sha = com.google.common.hash.Hashing.sha256().hashBytes(bytes);
            return CompletableFuture.runAsync(() -> {
                try {
                    cache.writeIfNeeded(this.catalog.json(CATALOG), bytes, sha);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The fixed venue room: a stone-brick shell with a south doorway. */
    private CompletableFuture<?> writeFixed(CachedOutput cache) {
        List<String> palette = List.of(STONE_BRICKS, DECOR);
        JsonObject root = new JsonObject();
        root.addProperty("w", WIDTH);
        root.addProperty("h", HEIGHT);
        root.addProperty("d", DEPTH);
        JsonArray paletteJson = new JsonArray();
        palette.forEach(paletteJson::add);
        root.add("palette", paletteJson);
        JsonArray blocks = new JsonArray();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    String id = fixedStateAt(x, y, z);
                    if (id == null) {
                        continue;
                    }
                    JsonArray entry = new JsonArray();
                    entry.add(x);
                    entry.add(y);
                    entry.add(z);
                    entry.add(palette.indexOf(id));
                    blocks.add(entry);
                }
            }
        }
        root.add("blocks", blocks);
        byte[] bytes = GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
        return CompletableFuture.runAsync(() -> {
            try {
                cache.writeIfNeeded(this.rooms.json(FALLBACK_HALL), bytes,
                        com.google.common.hash.Hashing.sha256().hashBytes(bytes));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static String fixedStateAt(int x, int y, int z) {
        if (y == 0 || y == HEIGHT - 1) {
            return STONE_BRICKS;
        }
        boolean perimeter = x == 0 || x == WIDTH - 1 || z == 0 || z == DEPTH - 1;
        if (perimeter) {
            boolean doorway = z == DEPTH - 1 && x == WIDTH / 2;
            return doorway ? null : STONE_BRICKS;
        }
        if ((x == 2 || x == WIDTH - 3) && (z == 2 || z == DEPTH - 3)) {
            return STONE_BRICKS;
        }
        if (x == WIDTH / 2 && z == DEPTH / 2) {
            return DECOR;
        }
        return null;
    }

    @Override
    public String getName() {
        return "Room resources";
    }

    /** The export directory: the gradle-provided absolute path, or the relative default. */
    private static Path resolveExportRoot() {
        String configured = System.getProperty("roomExportsDir");
        return configured != null && !configured.isBlank() ? Path.of(configured) : Path.of("room-exports");
    }
}
