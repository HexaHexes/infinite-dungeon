package org.bitwisemadness.infinitedungeon.rooms;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The multi-room index: the game half of the content bridge. Scans the
 * datapack resources the ahead-of-time export ships
 * ({@code data/infinite_dungeon/rooms/<kind>/<theme>-<depth>-<n>.json}),
 * parses each into a {@link RoomLayout}, and indexes the variants by dungeon
 * depth so a venue picks the room for its depth. The export's manifest names
 * the depths; this index resolves them back at generation time.
 *
 * <p>Pure over the resource manager: a missing directory yields an empty index,
 * a malformed file is skipped, never fatal. The live fetch of the same shape is
 * the follow-up.</p>
 */
public final class RoomIndex {

    private static final String ROOT = "rooms";

    private final Map<Integer, List<RoomLayout>> byDepth;

    private RoomIndex(Map<Integer, List<RoomLayout>> byDepth) {
        this.byDepth = byDepth;
    }

    private static final Map<MinecraftServer, RoomIndex> CACHE = new WeakHashMap<>();

    /** The index for a level, cached until the next datapack reload. */
    public static RoomIndex load(ServerLevelAccessor level) {
        MinecraftServer server = level.getLevel().getServer();
        synchronized (CACHE) {
            RoomIndex cached = CACHE.get(server);
            if (cached != null) {
                return cached;
            }
            RoomIndex index = scan(server.getResourceManager());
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

    /** Scans and parses the exported rooms of a resource manager. */
    private static RoomIndex scan(ResourceManager manager) {
        Map<Integer, List<RoomLayout>> byDepth = new HashMap<>();
        Map<ResourceLocation, Resource> resources = manager.listResources(ROOT,
                id -> id.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            int depth = depthOf(entry.getKey().getPath());
            if (depth < 0) {
                continue;
            }
            try (var input = entry.getValue().open()) {
                RoomLayout layout = RoomLayoutParser.parse(
                        new String(input.readAllBytes(), StandardCharsets.UTF_8));
                byDepth.computeIfAbsent(depth, key -> new ArrayList<>()).add(layout);
            } catch (IOException | RuntimeException ignored) {
                // A malformed room is skipped - the venue falls back.
            }
        }
        return new RoomIndex(byDepth);
    }

    /** A room for the depth, chosen deterministically from the variants. */
    public Optional<RoomLayout> pick(int depth, long seed) {
        List<RoomLayout> rooms = byDepth.get(depth);
        if (rooms == null || rooms.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(rooms.get((int) Math.floorMod(seed, rooms.size())));
    }

    /** The depths the export populated. */
    public java.util.Set<Integer> depths() {
        return byDepth.keySet();
    }

    /** The dungeon depth encoded in a room resource name {@code <theme>-<depth>-<n>}. */
    static int depthOf(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.endsWith(".json")) {
            name = name.substring(0, name.length() - 5);
        }
        String[] parts = name.split("-");
        if (parts.length < 2) {
            return -1;
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** The export's resource id for a kind, theme, depth, and variant. */
    public static ResourceLocation resourceId(String kind, String theme, int depth, int variant) {
        return ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID,
                ROOT + "/" + kind + "/" + theme + "-" + depth + "-" + variant + ".json");
    }
}
