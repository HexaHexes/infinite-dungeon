package org.bitwisemadness.infinitedungeon.content;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import org.bitwisemadness.infinitedungeon.rooms.RoomLayout;
import org.bitwisemadness.infinitedungeon.rooms.RoomLayoutParser;

/**
 * The per-world content store: the reconciled content the game holds, keyed by
 * catalog id, each item carrying its metadata (kind, hash, producer) and its
 * assembled payload. It is the persistent write half of the reconciliation - the
 * sync writes here, the catalog the game diffs next time is this store, and
 * venues/worldgen read the layout from it first - so the store, not the shipped
 * datapack, becomes the live content view. An unreadable payload yields empty,
 * never a crash.
 */
public final class ContentStore extends SavedData {

    private static final String STORAGE_KEY = "infinite_dungeon_content";

    private static final Factory<ContentStore> FACTORY =
            new Factory<>(ContentStore::new, ContentStore::load);

    /** One stored item: its metadata and its assembled payload (the layout JSON). */
    public record Entry(String kind, String theme, int depth, String hash, String producer, String payload) {
    }

    private String version = "";
    private static final int MAX_ENTRIES = 1024;

    /** Each entry's serialised NBT, reused across saves until the entry changes. */
    private final Map<String, CompoundTag> tags = new HashMap<>();

    private final Map<String, Entry> entries = new LinkedHashMap<>(MAX_ENTRIES + 1, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
            if (size() > MAX_ENTRIES) {
                tags.remove(eldest.getKey());
                return true;
            }
            return false;
        }
    };

    private ContentStore() {
    }

    /** The record of a level's saved data. */
    public static ContentStore of(ServerLevelAccessor level) {
        return level.getLevel().getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, STORAGE_KEY);
    }

    /** The content version the store was last synced to. */
    public String version() {
        return version;
    }

    /** Stamps the synced content version. */
    public void syncVersion(String synced) {
        if (!synced.equals(version)) {
            version = synced;
            setDirty();
        }
    }

    /** Stores an item, replacing any prior copy at the same id (idempotent). */
    public void put(String id, Entry entry) {
        entries.put(id, entry);
        tags.remove(id);
        setDirty();
    }

    /** The parsed layout for an id, or empty when absent or unreadable. */
    public Optional<RoomLayout> layout(String id) {
        Entry entry = entries.get(id);
        if (entry == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(RoomLayoutParser.parse(entry.payload()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** The catalog of what the store holds, for the next diff. */
    public ContentCatalog catalog() {
        List<ContentCatalog.Record> records = new ArrayList<>(entries.size());
        for (Map.Entry<String, Entry> item : entries.entrySet()) {
            Entry entry = item.getValue();
            records.add(new ContentCatalog.Record(
                    item.getKey(), entry.kind(), version, entry.hash(), entry.producer()));
        }
        return new ContentCatalog(version, records);
    }

    private static ContentStore load(CompoundTag tag, HolderLookup.Provider registries) {
        ContentStore store = new ContentStore();
        store.version = tag.getString("version");
        ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag item = list.getCompound(i);
            String id = item.getString("id");
            store.entries.put(id, new Entry(
                    item.getString("kind"), item.getString("theme"), item.getInt("depth"),
                    item.getString("hash"), item.getString("producer"), item.getString("payload")));
            store.tags.put(id, item.copy());
        }
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("version", version);
        ListTag list = new ListTag();
        for (Map.Entry<String, Entry> item : entries.entrySet()) {
            list.add(tags.computeIfAbsent(item.getKey(), id -> toTag(id, item.getValue())));
        }
        tag.put("entries", list);
        return tag;
    }

    private static CompoundTag toTag(String id, Entry entry) {
        CompoundTag itemTag = new CompoundTag();
        itemTag.putString("id", id);
        itemTag.putString("kind", entry.kind());
        itemTag.putString("theme", entry.theme());
        itemTag.putInt("depth", entry.depth());
        itemTag.putString("hash", entry.hash());
        itemTag.putString("producer", entry.producer());
        itemTag.putString("payload", entry.payload());
        return itemTag;
    }
}
