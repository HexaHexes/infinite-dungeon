package org.bitwisemadness.infinitedungeon.dialogue;

import java.util.Optional;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.config.DungeonConfigs;

/**
 * The game-side dialogue service: one resolver a shopkeeper calls. A dialogue
 * resolves from the ahead-of-time index first (the datapack resources), then -
 * when the index names no theme-depth - live from the serving's generic content
 * endpoint, then degrades to empty so the caller keeps its own default lines.
 * The dialogue mirror of {@link org.bitwisemadness.infinitedungeon.rooms.RoomService}.
 */
public final class DialogueService {

    /** The dialogue kind the live endpoint serves. */
    private static final String CONTENT_KIND = "dungeon-dialogue";

    private DialogueService() {
    }

    /** The ahead-of-time dialogue, from the local datapack index. */
    public static Optional<Dialogue> local(ServerLevelAccessor level, String theme, int depth, long seed) {
        return DialogueIndex.load(level).pick(theme, depth, seed);
    }

    /** The local dialogue, or a live fetch when the index names no theme-depth. Blocking; off-thread only. */
    public static Optional<Dialogue> resolve(ServerLevelAccessor level, String theme, int depth, long seed) {
        Optional<Dialogue> local = local(level, theme, depth, seed);
        if (local.isPresent()) {
            return local;
        }
        return ContentClient.fetch(DungeonConfigs.roomServiceUrl(), CONTENT_KIND, theme, depth)
                .flatMap(json -> {
                    try {
                        return Optional.of(Dialogue.parse(json));
                    } catch (RuntimeException e) {
                        return Optional.empty();
                    }
                });
    }
}
