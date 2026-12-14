package org.bitwisemadness.infinitedungeon.content;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.bitwisemadness.infinitedungeon.config.DungeonConfigs;

/**
 * Periodically reconciles the content store against the serving, off the server
 * thread, so venues find a warm, versioned room instead of paying a live fetch.
 * The interval keeps the polls cheap and the store skips unchanged content by
 * hash, so a steady-state reconcile transfers nothing.
 */
public final class ContentSyncScheduler {

    private static final int INTERVAL_TICKS = 600;

    private static int ticks;

    private ContentSyncScheduler() {
    }

    /** Ticks toward the next reconcile; fires the async sync when due. */
    public static void onTick(ServerTickEvent.Post event) {
        if (++ticks < INTERVAL_TICKS) {
            return;
        }
        ticks = 0;
        String url = DungeonConfigs.roomServiceUrl();
        if (url.isBlank()) {
            return;
        }
        ServerLevel overworld = event.getServer().overworld();
        ContentSynchronizer.syncAsync(overworld, url).exceptionally(error -> null);
    }
}
