package org.bitwisemadness.infinitedungeon.rooms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The consumer side of the layout contract: the parser accepts exactly the
 * shapes the serving's layout schema allows and rejects the rest. These cases
 * mirror {@code ContentSchemas.layout()} - positive dimensions, a non-empty
 * palette, and four-integer block entries with an in-range index - so a schema
 * change the parser does not follow fails here rather than skipping rooms.
 */
class RoomLayoutParserTest {

    @Test
    void acceptsAValidPaletteLayout() {
        RoomLayout layout = RoomLayoutParser.parse(
                "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,0]]}");
        assertEquals(7, layout.width());
        assertEquals(3, layout.height());
        assertEquals(7, layout.depth());
        assertEquals(1, layout.blocks().size());
        assertEquals("minecraft:stone_bricks", layout.blocks().get(0).id());
    }

    @Test
    void rejectsNonPositiveDimensions() {
        assertThrows(IllegalArgumentException.class, () -> RoomLayoutParser.parse(
                "{\"w\":0,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[]}"));
    }

    @Test
    void rejectsAnEmptyPalette() {
        assertThrows(IllegalArgumentException.class, () -> RoomLayoutParser.parse(
                "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[],\"blocks\":[]}"));
    }

    @Test
    void rejectsAnOutOfRangePaletteIndex() {
        assertThrows(IllegalArgumentException.class, () -> RoomLayoutParser.parse(
                "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,5]]}"));
    }

    @Test
    void rejectsAShortBlockEntry() {
        assertThrows(IllegalArgumentException.class, () -> RoomLayoutParser.parse(
                "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0]]}"));
    }
}
