package org.bitwisemadness.infinitedungeon.dialogue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The multi-dialogue index: the game half of the dialogue content kind. Scans
 * the datapack resources the ahead-of-time export ships
 * ({@code data/infinite_dungeon/dialogue/<kind>/<theme>-<depth>-<n>.json}),
 * parses each into a {@link Dialogue}, and indexes the variants by
 * {@code theme-depth} so a shopkeeper picks the line set for its floor. A missing
 * directory yields an empty index, a malformed file is skipped, never fatal.
 */
public final class DialogueIndex {

    private static final String ROOT = "dialogue";

    private final Map<String, List<Dialogue>> byKey;

    private DialogueIndex(Map<String, List<Dialogue>> byKey) {
        this.byKey = byKey;
    }

    private static final Map<MinecraftServer, DialogueIndex> CACHE = new WeakHashMap<>();

    /** The index for a level, cached until the next datapack reload. */
    public static DialogueIndex load(ServerLevelAccessor level) {
        MinecraftServer server = level.getLevel().getServer();
        synchronized (CACHE) {
            DialogueIndex cached = CACHE.get(server);
            if (cached != null) {
                return cached;
            }
            DialogueIndex index = scan(server.getResourceManager());
            CACHE.put(server, index);
            return index;
        }
    }

    /** Drops the cached index so the next load re-scans (the datapack reload). */
    public static void invalidate() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    /** Scans and parses the exported dialogues of a resource manager. */
    private static DialogueIndex scan(ResourceManager manager) {
        Map<String, List<Dialogue>> byKey = new HashMap<>();
        Map<net.minecraft.resources.ResourceLocation, Resource> resources = manager.listResources(ROOT,
                id -> id.getPath().endsWith(".json"));
        for (Map.Entry<net.minecraft.resources.ResourceLocation, Resource> entry : resources.entrySet()) {
            String key = keyOf(entry.getKey().getPath());
            if (key == null) {
                continue;
            }
            try (var input = entry.getValue().open()) {
                Dialogue dialogue = Dialogue.parse(
                        new String(input.readAllBytes(), StandardCharsets.UTF_8));
                byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(dialogue);
            } catch (IOException | RuntimeException ignored) {
                // A malformed dialogue is skipped - the caller falls back.
            }
        }
        return new DialogueIndex(byKey);
    }

    /** A dialogue for the theme and depth, chosen deterministically from the variants. */
    public Optional<Dialogue> pick(String theme, int depth, long seed) {
        List<Dialogue> dialogues = byKey.get(theme + "-" + depth);
        if (dialogues == null || dialogues.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(dialogues.get((int) Math.floorMod(seed, dialogues.size())));
    }

    /** The {@code theme-depth} key encoded in a dialogue resource name {@code <theme>-<depth>-<n>}. */
    static String keyOf(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.endsWith(".json")) {
            name = name.substring(0, name.length() - 5);
        }
        String[] parts = name.split("-");
        if (parts.length < 2) {
            return null;
        }
        return parts[0] + "-" + parts[1];
    }
}
