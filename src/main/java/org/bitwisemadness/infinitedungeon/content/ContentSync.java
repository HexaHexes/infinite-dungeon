package org.bitwisemadness.infinitedungeon.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The reconciliation diff: compares the serving's catalog against the game's
 * local one and returns the content to (re)fetch - every item the serving lists
 * whose hash differs from the local copy, keyed by the request coordinates
 * (kind, theme, depth) both sides can act on. The id schemes differ (the export
 * keys variants {@code <theme>-<depth>-<n>}, the serving keys by depth), so the
 * diff runs on the parsed coordinates, not the raw id.
 */
public final class ContentSync {

    /** A content request coordinate the game can fetch and the serving can serve. */
    public record Key(String kind, String theme, int depth) {
    }

    private ContentSync() {
    }

    /** The serving's items the local copy lacks, or holds an outdated hash for. */
    public static List<Key> pending(ContentCatalog serving, ContentCatalog local) {
        Map<Key, String> localHashes = new LinkedHashMap<>();
        for (ContentCatalog.Record record : local.records()) {
            Key key = keyOf(record);
            if (key != null) {
                localHashes.put(key, record.hash());
            }
        }
        List<Key> pending = new ArrayList<>();
        for (ContentCatalog.Record record : serving.records()) {
            Key key = keyOf(record);
            if (key != null && !record.hash().equals(localHashes.get(key))) {
                pending.add(key);
            }
        }
        return pending;
    }

    /** The request coordinate encoded in a catalog id {@code <kind>/<theme>-<depth>[-<n>]}. */
    static Key keyOf(ContentCatalog.Record record) {
        String id = record.id();
        int slash = id.indexOf('/');
        String tail = slash >= 0 ? id.substring(slash + 1) : id;
        String[] parts = tail.split("-");
        if (parts.length < 2) {
            return null;
        }
        try {
            return new Key(record.kind(), parts[0], Integer.parseInt(parts[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
