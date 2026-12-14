package org.bitwisemadness.infinitedungeon.content;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.bitwisemadness.infinitedungeon.config.DungeonConfigs;
import org.bitwisemadness.infinitedungeonapi.event.LayerEnteredEvent;

/**
 * Keeps the content store reconciled against the serving so venues find a warm,
 * versioned room instead of paying a live fetch. It reconciles when a player
 * crosses into a new layer - the moment the content ahead matters - and on a slow
 * baseline timer for changes no descent triggers. Both paths are the async sync
 * (off-thread, parallel, hashed), so a steady-state reconcile transfers nothing.
 */
public final class ContentSyncScheduler {

    private static final int BASELINE_TICKS = 600;

    private static int ticks;

    private ContentSyncScheduler() {
    }

    /** The slow baseline reconcile, for changes no descent triggers. */
    public static void onTick(ServerTickEvent.Post event) {
        if (++ticks < BASELINE_TICKS) {
            return;
        }
        ticks = 0;
        sync(event.getServer().overworld());
    }

    /** A player reached a new layer - prefetch what is ahead of them. */
    public static void onLayerEntered(LayerEnteredEvent event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            sync(server.overworld());
        }
    }

    private static void sync(ServerLevel level) {
        String url = DungeonConfigs.roomServiceUrl();
        if (url.isBlank()) {
            return;
        }
        ContentSynchronizer.syncAsync(level, url).exceptionally(error -> null);
    }
}
