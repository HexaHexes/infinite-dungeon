package org.bitwisemadness.infinitedungeon.rooms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places a {@link RoomLayout} into the world at an origin: each block's local
 * cell becomes {@code origin + local}. Unknown or absent block ids are skipped
 * (an air cell is simply not placed), so a room authored against a modded
 * palette still lands with its vanilla blocks. Generation-time safe: plain
 * {@code setBlock} with no neighbour updates, the same discipline the other
 * features use.
 */
public final class RoomPlacement {

    private RoomPlacement() {
    }

    public static void place(ServerLevelAccessor level, BlockPos origin, RoomLayout layout) {
        for (RoomLayout.Block block : layout.blocks()) {
            ResourceLocation id = ResourceLocation.tryParse(block.id());
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
                continue;
            }
            BlockState state = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
            level.setBlock(origin.offset(block.x(), block.y(), block.z()), state, 2);
        }
    }

    /** Whether a layout fits a room envelope of the given interior size. */
    public static boolean fits(RoomLayout layout, int width, int height, int depth) {
        return layout.width() <= width && layout.height() <= height && layout.depth() <= depth;
    }

    /** The origin that centres a layout in a room envelope at the given floor. */
    public static BlockPos centredOrigin(int centreX, int floorY, int centreZ, RoomLayout layout) {
        return new BlockPos(centreX - layout.width() / 2, floorY, centreZ - layout.depth() / 2);
    }

    /**
     * The side a room's doorway faces (0 north, 1 east, 2 south, 3 west), or
     * {@code -1} when no perimeter opening is found: the mid cell of a side at
     * {@code y == 1} is absent for the doorway, present for a wall. The venue
     * aligns its own doorway to this so the room is reachable.
     */
    public static int doorSide(RoomLayout layout) {
        int midX = layout.width() / 2;
        int midZ = layout.depth() / 2;
        if (!present(layout, midX, 1, 0)) {
            return 0;
        }
        if (!present(layout, layout.width() - 1, 1, midZ)) {
            return 1;
        }
        if (!present(layout, midX, 1, layout.depth() - 1)) {
            return 2;
        }
        if (!present(layout, 0, 1, midZ)) {
            return 3;
        }
        return -1;
    }

    private static boolean present(RoomLayout layout, int x, int y, int z) {
        for (RoomLayout.Block block : layout.blocks()) {
            if (block.x() == x && block.y() == y && block.z() == z) {
                return true;
            }
        }
        return false;
    }
}
