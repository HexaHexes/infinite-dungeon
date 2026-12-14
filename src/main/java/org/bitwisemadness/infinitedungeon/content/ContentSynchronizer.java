package org.bitwisemadness.infinitedungeon.content;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.dialogue.ContentClient;

/**
 * The reconciliation driver: fetches the serving's catalog, diffs it against the
 * store, and pulls each pending item into the store under its serving hash. The
 * blocking {@link #sync} suits a caller already on the server thread; the
 * responsive {@link #syncAsync} runs the catalog and per-item fetches off the
 * server thread - the items in parallel - and applies the result on it, so a
 * reconcile never stalls the tick or worldgen. Store access stays on the server
 * thread either way.
 */
public final class ContentSynchronizer {

    /** A dedicated, bounded pool for the per-item fetches - never the shared common pool. */
    private static final java.util.concurrent.ExecutorService PARALLEL =
            java.util.concurrent.Executors.newFixedThreadPool(8);

    private ContentSynchronizer() {
    }

    /** Reconciles on the caller's thread (the server thread); blocks on the network. */
    public static int sync(ServerLevelAccessor level, String baseUrl) {
        ContentStore store = ContentStore.of(level);
        Fetched fetched = fetchPending(baseUrl, store.catalog());
        fetched.entries().forEach(store::put);
        if (!fetched.entries().isEmpty()) {
            store.syncVersion(fetched.version());
        }
        return fetched.entries().size();
    }

    /** Fetches off the server thread (in parallel), then stores on it; completes when stored. */
    public static CompletableFuture<Integer> syncAsync(ServerLevelAccessor level, String baseUrl) {
        MinecraftServer server = level.getLevel().getServer();
        ContentCatalog local = ContentStore.of(level).catalog();
        CompletableFuture<Integer> result = new CompletableFuture<>();
        CompletableFuture.supplyAsync(() -> fetchPending(baseUrl, local)).whenComplete((fetched, error) -> {
            if (error != null) {
                result.completeExceptionally(error);
                return;
            }
            server.execute(() -> {
                ContentStore store = ContentStore.of(level);
                fetched.entries().forEach(store::put);
                if (!fetched.entries().isEmpty()) {
                    store.syncVersion(fetched.version());
                }
                result.complete(fetched.entries().size());
            });
        });
        return result;
    }

    private record Fetched(String version, Map<String, ContentStore.Entry> entries) {
    }

    /** The serving's pending items, fetched - each content fetch runs in parallel. */
    private static Fetched fetchPending(String baseUrl, ContentCatalog local) {
        Optional<ContentCatalog> serving = ContentCatalogClient.fetch(baseUrl);
        if (serving.isEmpty()) {
            return new Fetched("", Map.of());
        }
        List<ContentSync.Key> pending = ContentSync.pending(serving.get(), local);
        List<CompletableFuture<Map.Entry<String, ContentStore.Entry>>> fetches = new ArrayList<>(pending.size());
        for (ContentSync.Key key : pending) {
            String id = key.kind() + "/" + key.theme() + "-" + key.depth();
            Optional<ContentCatalog.Record> record = serving.get().record(id);
            if (record.isEmpty()) {
                continue;
            }
            fetches.add(CompletableFuture.supplyAsync(() -> {
                Optional<String> payload = ContentClient.fetch(baseUrl, key.kind(), key.theme(), key.depth());
                return payload.map(body -> Map.entry(id, new ContentStore.Entry(
                        key.kind(), key.theme(), key.depth(),
                        record.get().hash(), record.get().producer(), body))).orElse(null);
            }, PARALLEL));
        }
        Map<String, ContentStore.Entry> entries = new HashMap<>();
        for (CompletableFuture<Map.Entry<String, ContentStore.Entry>> fetch : fetches) {
            try {
                Map.Entry<String, ContentStore.Entry> entry = fetch.join();
                if (entry != null) {
                    entries.put(entry.getKey(), entry.getValue());
                }
            } catch (RuntimeException ignored) {
                // A failed item is retried on the next reconcile.
            }
        }
        return new Fetched(serving.get().version(), entries);
    }
}
