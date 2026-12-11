package org.bitwisemadness.infinitedungeon.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The reconciliation diff: what the serving has that the local copy lacks or hashes differently. */
class ContentSyncTest {

    private static ContentCatalog catalog(ContentCatalog.Record... records) {
        return new ContentCatalog("v1", List.of(records));
    }

    @Test
    void pendingListsItemsMissingLocally() {
        ContentCatalog serving = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2", "dungeon-chamber", "v1", "A", "model"),
                new ContentCatalog.Record("dungeon-gauntlet/crimson-7", "dungeon-gauntlet", "v1", "B", "model"));
        ContentCatalog local = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2-1", "dungeon-chamber", "v1", "A", "algorithm"));

        List<ContentSync.Key> pending = ContentSync.pending(serving, local);

        assertEquals(1, pending.size());
        assertEquals("dungeon-gauntlet", pending.get(0).kind());
        assertEquals("crimson", pending.get(0).theme());
        assertEquals(7, pending.get(0).depth());
    }

    @Test
    void aChangedHashIsPending() {
        ContentCatalog serving = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2", "dungeon-chamber", "v1", "NEW", "model"));
        ContentCatalog local = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2-1", "dungeon-chamber", "v1", "OLD", "algorithm"));

        assertEquals(1, ContentSync.pending(serving, local).size());
    }

    @Test
    void aMatchingHashIsNotPending() {
        ContentCatalog serving = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2", "dungeon-chamber", "v1", "SAME", "model"));
        ContentCatalog local = catalog(
                new ContentCatalog.Record("dungeon-chamber/stone-2-1", "dungeon-chamber", "v1", "SAME", "algorithm"));

        assertTrue(ContentSync.pending(serving, local).isEmpty());
    }
}
