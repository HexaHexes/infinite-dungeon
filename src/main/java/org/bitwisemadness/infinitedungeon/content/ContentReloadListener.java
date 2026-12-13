package org.bitwisemadness.infinitedungeon.content;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.bitwisemadness.infinitedungeon.dialogue.DialogueIndex;
import org.bitwisemadness.infinitedungeon.rooms.RoomIndex;

/**
 * Drops the cached content indexes when the server reloads its datapacks, so the
 * venues and services re-scan the refreshed resources. The cache lives for a
 * reload's lifetime, so worldgen scans once per reload instead of once per cell.
 */
public final class ContentReloadListener {

    private ContentReloadListener() {
    }

    /** Registers the invalidation listener; called from the mod constructor. */
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) manager -> {
            RoomIndex.invalidate();
            DialogueIndex.invalidate();
        });
    }
}
