package org.bitwisemadness.infinitedungeon.rooms;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The game-side room consumer: the ahead-of-time room resource (in the
 * serving stack's JSON shape) loads, fits a room envelope, and places its
 * blocks into the world. The live HTTP fetch is the follow-up; the format is
 * shared, so a fetched room drops in unchanged.
 */
@GameTestHolder(InfiniteDungeon.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RoomConsumerGameTests {

    private RoomConsumerGameTests() {
    }

    /** The committed room resource parses to the expected layout. */
    @GameTest(template = "empty")
    public static void room_resource_parses_and_fits_the_hall(GameTestHelper helper) {
        var room = RoomSource.load(helper.getLevel(), RoomSource.FALLBACK_HALL);
        helper.assertTrue(room.isPresent(), "the committed fallback room must load");
        RoomLayout layout = room.get();
        helper.assertTrue(layout.width() == 7 && layout.height() == 5 && layout.depth() == 7,
                "the room must be the fixed 7x5x7, got "
                        + layout.width() + "x" + layout.height() + "x" + layout.depth());
        helper.assertTrue(!layout.blocks().isEmpty(), "the room must carry its blocks");
        helper.assertTrue(RoomPlacement.fits(layout, 9, 20, 9),
                "the room must fit the 9x9 hall envelope");
        helper.succeed();
    }

    /** The room's blocks place at their local cells from the origin. */
    @GameTest(template = "empty")
    public static void room_places_its_blocks(GameTestHelper helper) {
        RoomLayout layout = RoomSource.load(helper.getLevel(), RoomSource.FALLBACK_HALL).orElseThrow();
        BlockPos origin = helper.absolutePos(new BlockPos(0, 3, 0));
        RoomPlacement.place(helper.getLevel(), origin, layout);
        helper.assertTrue(helper.getLevel().getBlockState(origin).is(Blocks.STONE_BRICKS),
                "the floor corner must be placed");
        helper.assertTrue(helper.getLevel().getBlockState(origin.offset(3, 1, 3))
                        .is(Blocks.CHISELED_STONE_BRICKS),
                "the decorated centre must be placed");
        helper.assertTrue(helper.getLevel().getBlockState(origin.offset(3, 4, 3)).is(Blocks.STONE_BRICKS),
                "the ceiling must be placed");
        helper.succeed();
    }

    /** The multi-room index scans the exported depths and picks per depth. */
    @GameTest(template = "empty")
    public static void room_index_scans_and_picks_per_depth(GameTestHelper helper) {
        RoomIndex index = RoomIndex.load(helper.getLevel());
        helper.assertTrue(index.depths().contains(2) && index.depths().contains(7),
                "the index must carry the exported depths, got " + index.depths());

        var shallow = index.pick(2, 42L);
        helper.assertTrue(shallow.isPresent(), "depth 2 must resolve a room");
        helper.assertTrue(shallow.equals(index.pick(2, 42L)),
                "the same depth and seed must resolve the same room");
        helper.assertTrue(RoomPlacement.fits(shallow.get(), 7, 20, 7),
                "the exported room must fit the fallback hall's interior, got "
                        + shallow.get().width() + "x" + shallow.get().depth());
        helper.assertTrue(index.pick(99, 42L).isEmpty(), "an unexported depth must resolve nothing");
        helper.succeed();
    }

    /** The live client fetches a room from the serving and places it. */
    @GameTest(template = "empty")
    public static void room_client_fetches_a_live_room(GameTestHelper helper) throws Exception {
        String layout = "{\"w\":7,\"h\":5,\"d\":7,"
                + "\"palette\":[\"minecraft:stone_bricks\",\"minecraft:chiseled_stone_bricks\"],"
                + "\"blocks\":[[0,0,0,0],[3,1,3,1]]}";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/rooms/generate", exchange -> {
            byte[] body = ("{\"id\":\"x\",\"kind\":\"dungeon-chamber\",\"producer\":\"algorithm\","
                    + "\"layout\":" + layout + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            var room = RoomClient.fetch(baseUrl, "dungeon-chamber", "stone", 2);
            helper.assertTrue(room.isPresent(), "the client must fetch the served room");
            helper.assertTrue(room.get().width() == 7, "the fetched layout must parse");
            BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
            RoomPlacement.place(helper.getLevel(), origin, room.get());
            helper.assertTrue(helper.getLevel().getBlockState(origin).is(Blocks.STONE_BRICKS),
                    "the fetched room's floor must place");
        } finally {
            server.stop(0);
        }
        helper.succeed();
    }

    /** The service resolves the ahead-of-time room first, never the network. */
    @GameTest(template = "empty")
    public static void room_service_resolves_local_first(GameTestHelper helper) {
        var room = RoomService.local(helper.getLevel(), 2, 42L);
        helper.assertTrue(room.isPresent(), "the AOT index must serve a depth-2 room");
        var async = RoomService.resolveAsync(helper.getLevel(), 2, 42L, "stone");
        helper.assertTrue(async.isDone() && async.join().isPresent(),
                "a local room must complete immediately without a live fetch");
        helper.succeed();
    }

    /** The service fetches live when the index names no depth, and degrades without a URL. */
    @GameTest(template = "empty")
    public static void room_service_fetches_live_then_degrades(GameTestHelper helper) throws Exception {
        String wasUrl = org.bitwisemadness.infinitedungeon.config.DungeonConfigs.roomServiceUrl();
        String layout = "{\"w\":7,\"h\":5,\"d\":7,"
                + "\"palette\":[\"minecraft:stone_bricks\"],"
                + "\"blocks\":[[0,0,0,0]]}";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/rooms/generate", exchange -> {
            byte[] body = ("{\"layout\":" + layout + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            org.bitwisemadness.infinitedungeon.config.DungeonConfigs.setRoomServiceUrl(
                    "http://127.0.0.1:" + server.getAddress().getPort());
            var live = RoomService.resolve(helper.getLevel(), 99, 1L, "stone");
            helper.assertTrue(live.isPresent(), "an absent depth must fetch live from the serving");

            org.bitwisemadness.infinitedungeon.config.DungeonConfigs.setRoomServiceUrl("");
            helper.assertTrue(RoomService.resolve(helper.getLevel(), 99, 1L, "stone").isEmpty(),
                    "without a URL the service degrades to empty");
        } finally {
            server.stop(0);
            org.bitwisemadness.infinitedungeon.config.DungeonConfigs.setRoomServiceUrl(wasUrl);
        }
        helper.succeed();
    }

    /** An absent resource yields no room - the caller keeps its own shell. */
    @GameTest(template = "empty")
    public static void missing_room_resource_is_empty(GameTestHelper helper) {
        helper.assertTrue(RoomSource.load(helper.getLevel(),
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                InfiniteDungeon.MOD_ID, "rooms/does_not_exist.json"))
                .isEmpty(),
                "a missing room resource must yield no room");
        helper.succeed();
    }

    /** The served room fits the hall interior and its doorway is detected. */
    @GameTest(template = "empty")
    public static void served_room_fits_the_hall_and_detects_its_door(GameTestHelper helper) {
        RoomLayout room = RoomSource.load(helper.getLevel(), RoomSource.FALLBACK_HALL).orElseThrow();
        helper.assertTrue(RoomPlacement.fits(room, 7, 20, 7),
                "the 7x5x7 room must fit the 7x7 hall interior");
        helper.assertTrue(RoomPlacement.doorSide(room) == 2,
                "the sample room's south doorway must be detected, got " + RoomPlacement.doorSide(room));
        helper.succeed();
    }

    /** The room centres in the hall envelope and lands on the floor. */
    @GameTest(template = "empty")
    public static void room_centres_in_the_hall_and_places_on_the_floor(GameTestHelper helper) {
        RoomLayout room = RoomSource.load(helper.getLevel(), RoomSource.FALLBACK_HALL).orElseThrow();
        BlockPos centre = helper.absolutePos(new BlockPos(4, 1, 4));
        BlockPos origin = RoomPlacement.centredOrigin(centre.getX(), centre.getY(), centre.getZ(), room);
        helper.assertTrue(origin.getX() == centre.getX() - room.width() / 2
                        && origin.getZ() == centre.getZ() - room.depth() / 2,
                "the origin must offset the room by half its size around the centre");
        RoomPlacement.place(helper.getLevel(), origin, room);
        helper.assertTrue(helper.getLevel().getBlockState(origin).is(Blocks.STONE_BRICKS),
                "the room floor must place at the centred origin");
        helper.assertTrue(helper.getLevel().getBlockState(origin.offset(3, 1, 3))
                        .is(Blocks.CHISELED_STONE_BRICKS),
                "the decorated centre must place inside the hall");
        helper.succeed();
    }

    /** The export's content catalog loads and lists the items it shipped. */
    @GameTest(template = "empty")
    public static void content_catalog_lists_the_exported_items(GameTestHelper helper) {
        var catalog = org.bitwisemadness.infinitedungeon.content.ContentCatalog.load(helper.getLevel());
        helper.assertTrue(catalog.records().size() == 4,
                "the export's four records must load, got " + catalog.records().size());
        helper.assertTrue(catalog.record("dungeon-chamber/stone-2-1").isPresent(),
                "the chamber record must be catalogued");
        helper.assertTrue(catalog.byKind("dungeon-dialogue").size() == 1,
                "the dialogue must be catalogued by kind");
        helper.succeed();
    }

    /** The store holds a layout and catalogs it back for the next diff. */
    @GameTest(template = "empty")
    public static void content_store_holds_and_catalogs_items(GameTestHelper helper) {
        var store = org.bitwisemadness.infinitedungeon.content.ContentStore.of(helper.getLevel());
        store.put("dungeon-chamber/stone-2",
                new org.bitwisemadness.infinitedungeon.content.ContentStore.Entry(
                        "dungeon-chamber", "stone", 2, "abc", "model",
                        "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,0]]}"));
        store.syncVersion("v9");
        helper.assertTrue(store.catalog().record("dungeon-chamber/stone-2").isPresent(),
                "the store must catalog the item it holds");
        helper.assertTrue(store.layout("dungeon-chamber/stone-2").isPresent(),
                "the store must return the parsed layout");
        helper.succeed();
    }

    /** The synchronizer pulls the serving's pending content into the store. */
    @GameTest(template = "empty")
    public static void content_sync_pulls_and_stores(GameTestHelper helper) throws Exception {
        String layout = "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,0]]}";
        String catalog = "{\"version\":\"v9\",\"records\":[{\"id\":\"dungeon-chamber/stone-2\","
                + "\"kind\":\"dungeon-chamber\",\"version\":\"v9\",\"hash\":\"h1\",\"producer\":\"model\"}]}";
        String content = "{\"content\":" + new com.google.gson.Gson().toJson(layout) + "}";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/content/catalog", exchange -> respondJson(exchange, catalog));
        server.createContext("/v1/content/generate", exchange -> respondJson(exchange, content));
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            int pulled = org.bitwisemadness.infinitedungeon.content.ContentSynchronizer.sync(
                    helper.getLevel(), base);
            helper.assertTrue(pulled == 1, "the sync must pull one item, got " + pulled);
            var store = org.bitwisemadness.infinitedungeon.content.ContentStore.of(helper.getLevel());
            helper.assertTrue(store.layout("dungeon-chamber/stone-2").isPresent(),
                    "the store must hold the pulled layout");
        } finally {
            server.stop(0);
        }
        helper.succeed();
    }

    /** The room index is cached across loads (the worldgen's per-cell read). */
    @GameTest(template = "empty")
    public static void room_index_is_cached(GameTestHelper helper) {
        var first = RoomIndex.load(helper.getLevel());
        var second = RoomIndex.load(helper.getLevel());
        helper.assertTrue(first == second, "the room index must be cached between loads");
        helper.succeed();
    }

    /** The async sync fetches off-thread and applies the result on the server thread. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void content_sync_async_applies(GameTestHelper helper) throws Exception {
        String layout = "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,0]]}";
        String catalog = "{\"version\":\"v9\",\"records\":[{\"id\":\"dungeon-chamber/stone-3\","
                + "\"kind\":\"dungeon-chamber\",\"version\":\"v9\",\"hash\":\"h3\",\"producer\":\"model\"}]}";
        String content = "{\"content\":" + new com.google.gson.Gson().toJson(layout) + "}";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/content/catalog", exchange -> respondJson(exchange, catalog));
        server.createContext("/v1/content/generate", exchange -> respondJson(exchange, content));
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        org.bitwisemadness.infinitedungeon.content.ContentSynchronizer.syncAsync(helper.getLevel(), base)
                .thenAccept(pulled -> helper.runAfterDelay(1, () -> {
                    var store = org.bitwisemadness.infinitedungeon.content.ContentStore.of(helper.getLevel());
                    helper.assertTrue(store.layout("dungeon-chamber/stone-3").isPresent(),
                            "the async sync must store the pulled layout");
                    server.stop(0);
                    helper.succeed();
                }));
    }

    /** The service reads the reconciled store before the AOT index or the network. */
    @GameTest(template = "empty")
    public static void room_service_reads_the_store_first(GameTestHelper helper) {
        var store = org.bitwisemadness.infinitedungeon.content.ContentStore.of(helper.getLevel());
        store.put("dungeon-chamber/stone-4", new org.bitwisemadness.infinitedungeon.content.ContentStore.Entry(
                "dungeon-chamber", "stone", 4, "h4", "model",
                "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],\"blocks\":[[0,0,0,0]]}"));
        var resolved = RoomService.resolve(helper.getLevel(), 4, 42L, "stone");
        helper.assertTrue(resolved.isPresent(), "the store's room must be served before the AOT index");
        helper.succeed();
    }

    /** The store bounds its entries, so the saved data does not grow without limit. */
    @GameTest(template = "empty")
    public static void content_store_bounds_its_entries(GameTestHelper helper) {
        var store = org.bitwisemadness.infinitedungeon.content.ContentStore.of(helper.getLevel());
        for (int i = 0; i < 1100; i++) {
            store.put("dungeon-chamber/bound-" + i,
                    new org.bitwisemadness.infinitedungeon.content.ContentStore.Entry(
                            "dungeon-chamber", "bound", i, "h", "algorithm",
                            "{\"w\":7,\"h\":3,\"d\":7,\"palette\":[\"minecraft:stone_bricks\"],"
                                    + "\"blocks\":[[0,0,0,0]]}"));
        }
        helper.assertTrue(store.catalog().records().size() <= 1024,
                "the store must bound its entries, saw " + store.catalog().records().size());
        helper.succeed();
    }

    private static void respondJson(com.sun.net.httpserver.HttpExchange exchange, String body) {
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
