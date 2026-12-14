package org.bitwisemadness.infinitedungeon.rooms;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.config.DungeonConfigs;
import org.bitwisemadness.infinitedungeon.content.ContentStore;

/**
 * The game-side content service: one resolver the venues call instead of each
 * wiring its own HTTP. A room resolves from the ahead-of-time index first (the
 * datapack resources), then - when the index names no depth - live from the
 * serving, then degrades to empty so the caller keeps its own shell.
 *
 * <p>The local lookup must run on the server thread (it walks the resource
 * manager); {@link #resolveAsync} does that now and moves only the live fetch
 * off the server thread, so the caller schedules the placement when the future
 * completes. Live fetches without a configured URL degrade to empty.</p>
 */
public final class RoomService {

    /** The room kind the live endpoint serves. */
    private static final String ROOM_KIND = "dungeon-chamber";

    /** The fallback hall's usable bounds - a live room must fit within them. */
    private static final int VENUE_WIDTH = 7;
    private static final int VENUE_HEIGHT = 5;
    private static final int VENUE_DEPTH = 7;

    private RoomService() {
    }

    /** The ahead-of-time room for the depth, from the local datapack index. */
    public static Optional<RoomLayout> local(ServerLevelAccessor level, int depth, long seed) {
        return RoomIndex.load(level).pick(depth, seed);
    }

    /** The reconciled store's room, else the AOT room, else a live fetch. Blocking; server thread. */
    public static Optional<RoomLayout> resolve(ServerLevelAccessor level, int depth, long seed, String theme) {
        Optional<RoomLayout> stored = storedRoom(level, depth, theme);
        if (stored.isPresent()) {
            return stored;
        }
        Optional<RoomLayout> local = local(level, depth, seed);
        if (local.isPresent()) {
            return local;
        }
        return RoomClient.fetch(DungeonConfigs.roomServiceUrl(), ROOM_KIND, theme, depth,
                VENUE_WIDTH, VENUE_HEIGHT, VENUE_DEPTH);
    }

    /**
     * The local room now (server thread), else the live fetch off the server
     * thread; the caller schedules the placement on the server thread when the
     * future completes.
     */
    public static CompletableFuture<Optional<RoomLayout>> resolveAsync(
            ServerLevelAccessor level, int depth, long seed, String theme) {
        Optional<RoomLayout> stored = storedRoom(level, depth, theme);
        if (stored.isPresent()) {
            return CompletableFuture.completedFuture(stored);
        }
        Optional<RoomLayout> local = local(level, depth, seed);
        if (local.isPresent()) {
            return CompletableFuture.completedFuture(local);
        }
        String url = DungeonConfigs.roomServiceUrl();
        return CompletableFuture.supplyAsync(() -> RoomClient.fetch(url, ROOM_KIND, theme, depth,
                VENUE_WIDTH, VENUE_HEIGHT, VENUE_DEPTH));
    }

    /** The reconciled room the store holds for the depth and theme, if any. */
    private static Optional<RoomLayout> storedRoom(ServerLevelAccessor level, int depth, String theme) {
        return ContentStore.of(level).layout(ROOM_KIND + "/" + theme + "-" + depth);
    }
}
