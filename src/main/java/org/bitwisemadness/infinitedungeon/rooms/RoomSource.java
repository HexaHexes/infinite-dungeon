package org.bitwisemadness.infinitedungeon.rooms;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.ServerLevelAccessor;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The room source: resolves a {@link RoomLayout} from the datapack resource the
 * serving's ahead-of-time output ships in
 * ({@code data/infinite_dungeon/rooms/<id>.json}), parsed with
 * {@link RoomLayoutParser}. A missing or malformed resource yields empty - the
 * caller falls back to its own shell - never a fabricated room. The live HTTP
 * fetch of the same shape from {@code /v1/rooms/generate} is the follow-up; the
 * format is shared, so a fetched room drops in unchanged.
 */
public final class RoomSource {

    /** The committed ahead-of-time room the fallback hall carries. */
    public static final ResourceLocation FALLBACK_HALL =
            ResourceLocation.fromNamespaceAndPath(InfiniteDungeon.MOD_ID, "rooms/fallback_hall.json");

    private RoomSource() {
    }

    /** The parsed room, or empty when the resource is absent or malformed. */
    public static java.util.Optional<RoomLayout> load(ServerLevelAccessor level, ResourceLocation id) {
        var manager = level.getLevel().getServer().getResourceManager();
        java.util.Optional<Resource> resource = manager.getResource(id);
        if (resource.isEmpty()) {
            return java.util.Optional.empty();
        }
        try (var input = resource.get().open()) {
            String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return java.util.Optional.of(RoomLayoutParser.parse(json));
        } catch (IOException | RuntimeException e) {
            return java.util.Optional.empty();
        }
    }
}
