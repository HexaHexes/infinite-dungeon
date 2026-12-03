package org.bitwisemadness.infinitedungeon.rooms;

import java.util.List;
import java.util.Objects;

/**
 * A concrete room layout, the shape the serving stack's {@code RoomLayout}
 * serialises ({@code width}, {@code height}, {@code depth}, and a list of
 * blocks with local coordinates). The room consumer parses one from a datapack
 * resource - the ahead-of-time output - and places it into a dungeon room; a
 * live fetch of the same shape is the follow-up. Coordinates are the room's
 * local frame: the floor is {@code y == 0}.
 */
public record RoomLayout(int width, int height, int depth, List<Block> blocks) {

    /** One placed block at a local cell. */
    public record Block(int x, int y, int z, String id) {
        public Block {
            Objects.requireNonNull(id, "id");
        }
    }

    public RoomLayout {
        if (width < 1 || height < 1 || depth < 1) {
            throw new IllegalArgumentException(
                    "a room needs positive dimensions, got " + width + "x" + height + "x" + depth);
        }
        blocks = blocks == null ? List.of() : List.copyOf(blocks);
    }
}
