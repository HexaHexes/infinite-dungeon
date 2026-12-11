package org.bitwisemadness.infinitedungeon.content;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.dialogue.ContentClient;

/**
 * The reconciliation driver: fetches the serving's catalog, diffs it against the
 * store, and pulls each pending item into the store under its serving hash - the
 * one call that turns the catalog exchange into content the world can read. It
 * is blocking; a caller runs it off the server and worldgen threads.
 */
public final class ContentSynchronizer {

    private ContentSynchronizer() {
    }

    /** Reconciles the store against the serving at {@code baseUrl}; returns the items pulled. */
    public static int sync(ServerLevelAccessor level, String baseUrl) {
        Optional<ContentCatalog> serving = ContentCatalogClient.fetch(baseUrl);
        if (serving.isEmpty()) {
            return 0;
        }
        ContentStore store = ContentStore.of(level);
        List<ContentSync.Key> pending = ContentSync.pending(serving.get(), store.catalog());
        int pulled = 0;
        for (ContentSync.Key key : pending) {
            String id = key.kind() + "/" + key.theme() + "-" + key.depth();
            Optional<ContentCatalog.Record> record = serving.get().record(id);
            if (record.isEmpty()) {
                continue;
            }
            Optional<String> payload = ContentClient.fetch(baseUrl, key.kind(), key.theme(), key.depth());
            if (payload.isEmpty()) {
                continue;
            }
            store.put(id, new ContentStore.Entry(key.kind(), key.theme(), key.depth(),
                    record.get().hash(), record.get().producer(), payload.get()));
            pulled++;
        }
        store.syncVersion(serving.get().version());
        return pulled;
    }
}
