package org.bitwisemadness.infinitedungeon.config;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.bitwisemadness.infinitedungeon.announce.AnnouncementTexts;
import org.bitwisemadness.infinitedungeon.time.TimePolicy;

/**
 * The core mod's config file, starting with the announcement texts.
 *
 * <p>The texts are config-driven so a server operator rewords them without
 * touching data; the shipped defaults live in {@link AnnouncementTexts} and are
 * guarded by tests to stay ASCII-only. Feature PRs add their own entries here
 * as they need them.</p>
 *
 * <p>Registered as a COMMON config: the texts are pack-wide server behaviour,
 * readable on either distribution, and loaded at mod construction so no
 * world-load ordering can leave it unattached.</p>
 */
public final class DungeonConfigs {

    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<String> ADVENTURE_LOCK;
    private static final ModConfigSpec.ConfigValue<String> ANCHOR_FALLBACK;
    private static final ModConfigSpec.ConfigValue<String> BOSS_AWAKENING;
    private static final ModConfigSpec.ConfigValue<String> ROOM_EVENT;
    private static final ModConfigSpec.ConfigValue<String> PORTAL_NOT_ALLOWED;
    private static final ModConfigSpec.ConfigValue<String> LANE_SEALED;
    private static final ModConfigSpec.BooleanValue TIME_FLOWS;
    private static final ModConfigSpec.IntValue TIME_FIXED_TICK;
    private static final ModConfigSpec.ConfigValue<String> PORTAL_FRAME_BLOCK;
    private static final ModConfigSpec.ConfigValue<String> PORTAL_RETURN_MODE;
    private static final ModConfigSpec.BooleanValue PORTAL_REFORM_MISSING;
    private static final ModConfigSpec.ConfigValue<String> PORTAL_BUILDABLE_MODE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PORTAL_BUILDABLE_LIST;
    private static final ModConfigSpec.BooleanValue PORTAL_ALLOW_CONSTRUCTION;
    private static final ModConfigSpec.BooleanValue TOWER_ENTRANCE_ENABLED;
    private static final ModConfigSpec.BooleanValue TOWER_ENTRANCE_PORTAL;
    private static final ModConfigSpec.ConfigValue<String> ROOM_SERVICE_URL;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ADVENTURE_BREAKABLE;
    private static final ModConfigSpec.BooleanValue CORPSE_DESPAWN_WHEN_EMPTY;
    private static final ModConfigSpec.IntValue FLOORS_PER_LAYER_MIN;
    private static final ModConfigSpec.IntValue FLOORS_PER_LAYER_MAX;
    private static final ModConfigSpec.DoubleValue DIFFICULTY_BASE;
    private static final ModConfigSpec.DoubleValue DIFFICULTY_LINEAR_PER_FLOOR;
    private static final ModConfigSpec.DoubleValue DIFFICULTY_QUADRATIC_PER_LAYER;
    private static final ModConfigSpec.DoubleValue LOOT_QUANTITY_PER_POINT;
    private static final ModConfigSpec.DoubleValue LOOT_QUALITY_PER_POINT;
    private static final ModConfigSpec.DoubleValue MAGICULE_BASE;
    private static final ModConfigSpec.DoubleValue MAGICULE_LINEAR_PER_FLOOR;
    private static final ModConfigSpec.DoubleValue MAGICULE_QUADRATIC_PER_LAYER;
    private static final ModConfigSpec.BooleanValue MAGICULE_PARTICLES;
    private static final ModConfigSpec.DoubleValue MAGICULE_PARTICLE_DENSITY;
    private static final ModConfigSpec.ConfigValue<String> MAGICULE_PARTICLE_TINT;
    private static final ModConfigSpec.DoubleValue DENSITY_BASE;
    private static final ModConfigSpec.DoubleValue DENSITY_LINEAR_PER_FLOOR;
    private static final ModConfigSpec.DoubleValue DENSITY_QUADRATIC_PER_LAYER;
    private static final ModConfigSpec.DoubleValue DENSITY_PER_POINT;
    private static final ModConfigSpec.IntValue DENSITY_MAX_PER_CHUNK;
    private static final ModConfigSpec.DoubleValue SPAWNS_BASE_ATTEMPTS;
    private static final ModConfigSpec.IntValue SPAWNS_ATTEMPT_INTERVAL;
    private static final ModConfigSpec.IntValue SPAWNS_PLAYER_RANGE;
    private static final ModConfigSpec.BooleanValue SPAWNS_INTERIOR_ONLY;
    private static final ModConfigSpec.DoubleValue STRUCTURE_ELEVATION_AMOUNT;
    private static final ModConfigSpec.DoubleValue STRUCTURE_ELEVATION_RADIUS;
    private static final ModConfigSpec.DoubleValue DIFFICULTY_STAT_MULTIPLIER_PER_POINT;
    private static final ModConfigSpec.IntValue PARTY_RADIUS;
    private static final ModConfigSpec.DoubleValue PARTY_PER_MEMBER;
    private static final ModConfigSpec.BooleanValue MAGICULE_TENSURA_ATTRIBUTE_SCALING;
    private static final ModConfigSpec.DoubleValue BOSS_POWER_BAND_PERCENT;
    private static final ModConfigSpec.ConfigValue<String> BOSS_RECOVERING;
    private static final ModConfigSpec.IntValue BOSS_RESPAWN_COOLDOWN;
    private static final ModConfigSpec.IntValue BOSS_ENTRY_RADIUS;
    private static final ModConfigSpec.BooleanValue BOSS_BAR_ENABLED;
    private static final ModConfigSpec.IntValue MINIBOSS_START_LAYER;
    private static final ModConfigSpec.IntValue MINIBOSS_EVERY_N_FLOORS;
    private static final ModConfigSpec.DoubleValue MINIBOSS_STAT_MULTIPLIER;
    private static final ModConfigSpec.BooleanValue TREASURE_ROOMS_REQUIRE_KEY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("announcements");
        ADVENTURE_LOCK = builder
                .comment("Sent to a player when the adventure lock is applied to them.")
                .define("adventureLock", AnnouncementTexts.ADVENTURE_LOCK);
        ANCHOR_FALLBACK = builder
                .comment("Sent to a player when their destroyed anchor falls back to the world spawn.")
                .define("anchorFallback", AnnouncementTexts.ANCHOR_FALLBACK);
        BOSS_AWAKENING = builder
                .comment("Broadcast to a level when a floor's guardian awakens.")
                .define("bossAwakening", AnnouncementTexts.BOSS_AWAKENING);
        ROOM_EVENT = builder
                .comment("Broadcast to a level when a room event begins.")
                .define("roomEvent", AnnouncementTexts.ROOM_EVENT);
        PORTAL_NOT_ALLOWED = builder
                .comment("Shown when a portal may not be built here: the dimension gate")
                .comment("or the allowConstruction toggle refused it.")
                .define("portalNotAllowed", AnnouncementTexts.PORTAL_NOT_ALLOWED);
        LANE_SEALED = builder
                .comment("Shown when a layer transition portal refuses passage:")
                .comment("the layer's guardian has not fallen yet (boss gating).")
                .define("laneSealed", AnnouncementTexts.LANE_SEALED);
        BOSS_RECOVERING = builder
                .comment("Shown when a chamber is entered while the guardian still")
                .comment("recovers from its last defeat (issue #43).")
                .define("bossRecovering", AnnouncementTexts.BOSS_RECOVERING);
        builder.pop();
        builder.push("boss");
        BOSS_POWER_BAND_PERCENT = builder
                .comment("Half-width of the per-layer guardian power band, in percent:")
                .comment("selection fits candidates whose effective power (after depth")
                .comment("scaling; depth-exempt families measured raw) lands within")
                .comment("center * (1 -/+ percent/100), where center = roster median *")
                .comment("the difficulty curve at the layer (plan section 6). A")
                .comment("dimension profile's guardian.powerBandPercent overrides this.")
                .defineInRange("powerBandPercent", 30.0D, 0D, 100D);
        BOSS_RESPAWN_COOLDOWN = builder
                .comment("Seconds a defeated guardian's chamber waits before the")
                .comment("guardian returns on entry (plan section 6, default 600 -")
                .comment("repeatable farm content). A profile's guardian.respawnCooldown")
                .comment("overrides this. First spawn has no wait.")
                .defineInRange("respawnCooldownSeconds", 600, 0, 86400);
        BOSS_ENTRY_RADIUS = builder
                .comment("Blocks from a layer's departure interior at which a player")
                .comment("counts as entering the guardian's chamber.")
                .defineInRange("entryRadius", 16, 1, 64);
        BOSS_BAR_ENABLED = builder
                .comment("Show a boss bar for each fight entity (guardian, miniboss,")
                .comment("adopted boss) while it walks the level (issue #253).")
                .comment("Presentation only - no gameplay effect. Turning this off")
                .comment("reaps every visible bar on the next tick.")
                .define("bossBar", true);
        builder.pop();
        builder.push("miniboss");
        MINIBOSS_START_LAYER = builder
                .comment("First layer (inclusive) whose floors may field a miniboss")
                .comment("(plan section 6, default 3).")
                .defineInRange("startLayer", 3, 0, 1000);
        MINIBOSS_EVERY_N_FLOORS = builder
                .comment("One miniboss per this many floors within a layer (plan")
                .comment("section 6, default 3) - deeper layers with more floors get")
                .comment("more minibosses. Floor 0 never fields one: entrances are")
                .comment("safe rooms (plan section 11).")
                .defineInRange("everyNFloors", 3, 1, 100);
        MINIBOSS_STAT_MULTIPLIER = builder
                .comment("Miniboss stats multiply by this ON TOP of the depth-and-party")
                .comment("factor (plan section 7: the miniboss multiplier stacks last).")
                .defineInRange("statMultiplier", 2.0D, 0.1D, 100D);
        builder.pop();
        builder.push("treasure");
        TREASURE_ROOMS_REQUIRE_KEY = builder
                .comment("Whether sealed treasure rooms demand the miniboss key (plan")
                .comment("section 11; consumed by the treasure room issue).")
                .define("requireKey", true);
        builder.pop();
        builder.push("time");
        TIME_FLOWS = builder
                .comment("Whether the dungeon clock runs. The default is a plain day/night")
                .comment("cycle that dims skylight at night; off holds the time of day at fixedTick.")
                .comment("Either way: sleeping is flavour only and never sets a spawn point in the")
                .comment("dungeon.")
                .define("flows", TimePolicy.DEFAULT.flows());
        TIME_FIXED_TICK = builder
                .comment("The tick the clock is held at while flows is off. 6000 is noon,")
                .comment("13000 is around dusk, 18000 is midnight.")
                .defineInRange("fixedTick", TimePolicy.DEFAULT.fixedTick(), 0, TimePolicy.DAY_LENGTH - 1);
        builder.pop();
        builder.push("portal");
        PORTAL_FRAME_BLOCK = builder
                .comment("The block the dungeon portal's frame is built from. Any")
                .comment("nether-portal-shaped frame of this block ignites into a")
                .comment("dungeon portal; a nether portal needs obsidian.")
                .define("frameBlock", "minecraft:stone_bricks");
        PORTAL_RETURN_MODE = builder
                .comment("Where an exit portal sends you: 'entry_portal' returns to the")
                .comment("portal you entered through, 'world_spawn' always exits at the")
                .comment("overworld world spawn.")
                .define("returnMode", "entry_portal",
                        value -> "entry_portal".equals(value) || "world_spawn".equals(value));
        PORTAL_REFORM_MISSING = builder
                .comment("Re-form your anchor's portal at its old coordinates when the")
                .comment("frame has been destroyed (nether behaviour). When off, a")
                .comment("destroyed anchor falls back to the world spawn with a message.")
                .define("reformMissingPortal", true);
        PORTAL_BUILDABLE_MODE = builder
                .comment("Where dungeon portals may be built: 'whitelist' allows only the")
                .comment("listed dimensions, 'blacklist' allows every dimension except them.")
                .comment("Construction only: travel through an already-formed portal and the")
                .comment("mod's own dungeon entrance are never gated.")
                .define("buildableDimensions.mode", "whitelist",
                        value -> "whitelist".equals(value) || "blacklist".equals(value));
        PORTAL_BUILDABLE_LIST = builder
                .comment("The dimensions involved. The default keeps entrances to the")
                .comment("overworld and the dungeon itself, so nothing sprouts in the")
                .comment("Nether, the End, or another mod's dimension.")
                .defineListAllowEmpty("buildableDimensions.list",
                        List.of("minecraft:overworld",
                                org.bitwisemadness.infinitedungeon.spawn.SpawnPolicy.DUNGEON_DIMENSION),
                        () -> "minecraft:overworld",
                        value -> value instanceof String);
        PORTAL_ALLOW_CONSTRUCTION = builder
                .comment("When off, ignition attempts are refused with a message while")
                .comment("already-formed portals keep working: the 'entrance is an")
                .comment("admin-placed fixture' server mode.")
                .define("allowConstruction", true);
        builder.pop();
        builder.push("towerEntrance");
        TOWER_ENTRANCE_ENABLED = builder
                .comment("Whether the tower-entrance building (issue #199) generates as a")
                .comment("discoverable entrance. The register's global entrance rules bind")
                .comment("it: fixed predefined structure, minimal terrain alteration, no")
                .comment("exterior windows, identity-driven lighting. The portal treatment")
                .comment("inside it follows the API's entrance policy (api#58).")
                .define("enabled", true);
        TOWER_ENTRANCE_PORTAL = builder
                .comment("Whether the tower's portal treatment applies (issue #199, Piece 3):")
                .comment("the portal is active when the tower generates - present at")
                .comment("generation, like the DC tower entrances - gated by the API's")
                .comment("entrance policy. Off, the building ships with its obsidian shell")
                .comment("only, no active portal.")
                .define("portal", true);
        builder.pop();
        builder.push("rooms");
        ROOM_SERVICE_URL = builder
                .comment("The content serving's base URL for live room fetches (empty =")
                .comment("ahead-of-time datapack resources only).")
                .define("serviceUrl", "");
        builder.pop();
        builder.push("adventureLock");
        ADVENTURE_BREAKABLE = builder
                .comment("Blocks that may still be broken inside the dungeon while the")
                .comment("adventure lock holds. The default breaks nothing.")
                .defineListAllowEmpty("breakableBlocks", List.of(),
                        () -> "minecraft:stone",
                        value -> value instanceof String text
                                && org.bitwisemadness.infinitedungeonapi.data.ResourceRef
                                        .isValidLocation(text.trim()));
        builder.pop();
        // Root-level keys, named exactly as the plan (section 3): the band per
        // layer is at most 2048 blocks tall, so a floor is never forced under
        // 32 blocks by the cap.
        FLOORS_PER_LAYER_MIN = builder
                .comment("The fewest floors a dungeon layer may field. The exact count")
                .comment("per layer is derived from the world seed and layer index")
                .comment("within [floorsPerLayerMin, floorsPerLayerMax].")
                .defineInRange("floorsPerLayerMin", 5, 1, 64);
        FLOORS_PER_LAYER_MAX = builder
                .comment("The most floors a dungeon layer may field (see floorsPerLayerMin).")
                .comment("The first layer is the fixed-construction lobby and ignores both.")
                .defineInRange("floorsPerLayerMax", 10, 1, 64);
        builder.push("difficulty");
        DIFFICULTY_BASE = builder
                .comment("D(L,f) = base + linearPerFloor*f + quadraticPerLayer*L^2")
                .comment("(plan section 7). The curve's value at the lobby's entry")
                .comment("floor; 0 starts difficulty at pure scaling.")
                .defineInRange("base", 0D, 0D, 100D);
        DIFFICULTY_LINEAR_PER_FLOOR = builder
                .comment("The per-floor increment: difficulty grows linearly within a")
                .comment("layer as floors deepen (floor 0 is the entry band).")
                .defineInRange("linearPerFloor", 0.15D, 0D, 100D);
        DIFFICULTY_QUADRATIC_PER_LAYER = builder
                .comment("The per-layer squared increment: difficulty grows quadratically")
                .comment("between layers. 0 yields pure linear progression.")
                .defineInRange("quadraticPerLayer", 0.05D, 0D, 100D);
        DIFFICULTY_STAT_MULTIPLIER_PER_POINT = builder
                .comment("Spawn stat multiplier: effective = (1 + curve * this) *")
                .comment("partyMultiplier (plan section 7). The curve is the attribute's")
                .comment("own key - DIFFICULTY rows read D, MAGICULE rows read M.")
                .defineInRange("statMultiplierPerPoint", 1.0D, 0D, 100D);
        builder.pop();
        builder.push("loot");
        LOOT_QUANTITY_PER_POINT = builder
                .comment("Extra item count per point of D (issue #51): a rolled entry's")
                .comment("count becomes round(base * (1 + this * D)). 0 makes every")
                .comment("table flat, exactly as the pre-loot baseline.")
                .defineInRange("quantityPerPoint", 0.05D, 0D, 10D);
        LOOT_QUALITY_PER_POINT = builder
                .comment("Per-point share of a table's rare entries (issue #51): the")
                .comment("rare sub-pool passes its depth gate with probability this * D,")
                .comment("clamped to 1. 0 makes rare entries never drop.")
                .defineInRange("qualityPerPoint", 0.02D, 0D, 10D);
        builder.pop();
        builder.push("magicule");
        MAGICULE_BASE = builder
                .comment("M(L,f) = base + linearPerFloor*f + quadraticPerLayer*L^2")
                .comment("(plan section 7) - the same shape as difficulty with its own")
                .comment("coefficients. Ambient concentration; gameplay-neutral toward")
                .comment("players in the base mod.")
                .defineInRange("base", 0D, 0D, 100D);
        MAGICULE_LINEAR_PER_FLOOR = builder
                .comment("The per-floor increment: concentration grows linearly within")
                .comment("a layer as floors deepen (floor 0 is the entry band).")
                .defineInRange("linearPerFloor", 0.1D, 0D, 100D);
        MAGICULE_QUADRATIC_PER_LAYER = builder
                .comment("The per-layer squared increment: concentration grows")
                .comment("quadratically between layers. 0 yields pure linear growth.")
                .defineInRange("quadraticPerLayer", 0.04D, 0D, 100D);
        MAGICULE_PARTICLES = builder
                .comment("Ambient magicule particles around players in the dungeon:")
                .comment("vanilla dust textures only, emission density keyed to M.")
                .comment("Visual only - no gameplay effect.")
                .define("particles", true);
        MAGICULE_TENSURA_ATTRIBUTE_SCALING = builder
                .comment("Whether Tensura's magicule-specific attributes scale with M")
                .comment("at spawn (plan section 7, default on). Off: those attributes")
                .comment("scale with D instead - never dropped (the API's toggle).")
                .define("tensuraAttributeScaling", true);
        MAGICULE_PARTICLE_DENSITY = builder
                .comment("Particles per emission round per point of concentration (M).")
                .comment("0 suspends emission even while particles is on.")
                .defineInRange("particleDensity", 1.0D, 0D, 100D);
        MAGICULE_PARTICLE_TINT = builder
                .comment("Optional tint as RRGGBB hex; empty keeps the particle's own")
                .comment("white look. Tints the vanilla texture - never reskins it.")
                .define("particleTint", "",
                        value -> !(value instanceof String text)
                                || text.isEmpty() || text.matches("[0-9a-fA-F]{6}"));
        builder.pop();
        builder.push("density");
        DENSITY_BASE = builder
                .comment("S(L,f) = base + linearPerFloor*f + quadraticPerLayer*L^2")
                .comment("(plan section 7) - drives HOW MANY mobs spawn, never how")
                .comment("strong: per-mob strength is difficulty.*'s number.")
                .defineInRange("base", 0D, 0D, 100D);
        DENSITY_LINEAR_PER_FLOOR = builder
                .comment("The per-floor increment: density grows linearly within a")
                .comment("layer as floors deepen (floor 0 is the entry band).")
                .defineInRange("linearPerFloor", 0.1D, 0D, 100D);
        DENSITY_QUADRATIC_PER_LAYER = builder
                .comment("The per-layer squared increment: density grows quadratically")
                .comment("between layers. 0 yields pure linear progression.")
                .defineInRange("quadraticPerLayer", 0.03D, 0D, 100D);
        DENSITY_PER_POINT = builder
                .comment("Converts curve points to a spawn-target multiplier: the")
                .comment("effective target is base target * (1 + S * perPoint).")
                .comment("0 pins spawn targets to the baseline regardless of depth.")
                .defineInRange("perPoint", 0.5D, 0D, 100D);
        DENSITY_MAX_PER_CHUNK = builder
                .comment("Absolute safety clamp: a chunk's spawn target never exceeds")
                .comment("this, whatever the curve says.")
                .defineInRange("maxPerChunk", 24, 0, 1024);
        builder.pop();
        builder.push("spawns");
        SPAWNS_BASE_ATTEMPTS = builder
                .comment("Baseline ambient spawn attempts per chunk area per cycle")
                .comment("(plan section 9): the effective target is this times")
                .comment("(1 + S * density.perPoint), clamped by density.maxPerChunk.")
                .comment("0 disables ambient spawning outright.")
                .defineInRange("baseAttempts", 4.0D, 0D, 100D);
        SPAWNS_ATTEMPT_INTERVAL = builder
                .comment("Ticks between ambient spawn attempts at one chunk - the")
                .comment("vanilla mob-spawn cycle length; chunks stagger by phase.")
                .defineInRange("attemptInterval", 400, 20, 72000);
        SPAWNS_PLAYER_RANGE = builder
                .comment("No ambient spawn without a player within this many blocks of")
                .comment("the position (vanilla's activation distance).")
                .defineInRange("playerRange", 128, 16, 384);
        SPAWNS_INTERIOR_ONLY = builder
                .comment("Only NATURAL spawns inside dungeon interiors (issue #254):")
                .comment("in a dimension whose only terrain is structures, a position")
                .comment("that sees open sky is exterior - roofs, void cells, band gaps")
                .comment("and ledge tops are denied. Off restores exact vanilla")
                .comment("behaviour; the ambient spawner then keeps placing on roofs.")
                .define("interiorOnly", true);
        builder.pop();
        builder.push("structureElevation");
        STRUCTURE_ELEVATION_AMOUNT = builder
                .comment("Each magicule elevation source adds this much concentration")
                .comment("inside its radius (plan section 7): dungeon mouths, portals,")
                .comment("tower entrances. The record names amount and radius without")
                .comment("pinning values - these are implementation defaults; restart")
                .comment("to apply changes (sources persist, config is read at load).")
                .defineInRange("amount", 2.0D, 0D, 100D);
        STRUCTURE_ELEVATION_RADIUS = builder
                .comment("The radius in blocks each source reaches; boundary included.")
                .comment("Sources are position-only spheres: a source applies at its")
                .comment("coordinates in every dimension (precision follow-up tracked")
                .comment("in the API repo).")
                .defineInRange("radius", 16.0D, 0D, 256D);
        builder.pop();
        builder.push("party");
        PARTY_RADIUS = builder
                .comment("Presence radius (blocks) around a spawn: only online party")
                .comment("members inside it count toward the party multiplier (plan")
                .comment("section 8). The record pins the knob, not the default.")
                .defineInRange("radius", 32, 0, 256);
        PARTY_PER_MEMBER = builder
                .comment("Each ADDITIONAL present party member multiplies spawn strength")
                .comment("by this: multiplier = 1 + (present - 1) * perMember. 0 pins")
                .comment("spawns to solo strength regardless of party size.")
                .defineInRange("perMemberMultiplier", 0.5D, 0D, 100D);
        builder.pop();
        builder.push("integrations");
        builder.push("corpse");
        CORPSE_DESPAWN_WHEN_EMPTY = builder
                .comment("In the dungeon, remove a corpse once its inventory has been")
                .comment("fully reclaimed (Corpse's isEmpty), so emptied corpses do not")
                .comment("litter the floors. Off leaves every corpse in place.")
                .define("despawnWhenEmpty", true);
        builder.pop();
        builder.pop();
        SPEC = builder.build();
    }

    private DungeonConfigs() {
    }

    /** Registers the config file; called from the mod constructor. */
    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, SPEC);
    }

    /** The configured adventure lock text. */
    public static String adventureLock() {
        return ADVENTURE_LOCK.get();
    }

    /** The configured anchor fallback text. */
    public static String anchorFallback() {
        return ANCHOR_FALLBACK.get();
    }

    /** The configured boss awakening text. */
    public static String bossAwakening() {
        return BOSS_AWAKENING.get();
    }

    /** The default guardian power-band half-width in percent (plan section 6; default 30). */
    public static double bossPowerBandPercent() {
        return BOSS_POWER_BAND_PERCENT.get();
    }

    /** The guardian respawn cooldown in seconds (plan section 6; default 600). */
    public static int bossRespawnCooldownSeconds() {
        return BOSS_RESPAWN_COOLDOWN.get();
    }

    /** The chamber-entry proximity radius in blocks (issue #43; default 16). */
    public static int bossEntryRadius() {
        return BOSS_ENTRY_RADIUS.get();
    }

    /** Whether fight entities get a boss bar (issue #253; default on). */
    public static boolean bossBarEnabled() {
        return BOSS_BAR_ENABLED.get();
    }

    /**
     * Flips the boss-bar toggle through the real config value (issue #253).
     * Called by the gametests, which need the off switch provable without a
     * config file edit - the {@code setGuardianAssigned} seam's pattern.
     */
    public static void setBossBarEnabled(boolean enabled) {
        BOSS_BAR_ENABLED.set(enabled);
    }

    /** The within-cooldown chamber flavor message (issue #43). */
    public static String bossRecovering() {
        return BOSS_RECOVERING.get();
    }

    /** First layer (inclusive) fielding minibosses (plan section 6; default 3). */
    public static int minibossStartLayer() {
        return MINIBOSS_START_LAYER.get();
    }

    /** Floors between minibosses within a layer (plan section 6; default 3). */
    public static int minibossEveryNFloors() {
        return MINIBOSS_EVERY_N_FLOORS.get();
    }

    /** The miniboss stat stack multiplier (plan section 7; default 2.0). */
    public static double minibossStatMultiplier() {
        return MINIBOSS_STAT_MULTIPLIER.get();
    }

    /** Whether treasure rooms demand the key (plan section 11; default on). */
    public static boolean treasureRoomsRequireKey() {
        return TREASURE_ROOMS_REQUIRE_KEY.get();
    }

    /** The configured room event text. */
    public static String roomEvent() {
        return ROOM_EVENT.get();
    }

    /** The dungeon clock policy as the pure record. */
    public static TimePolicy timePolicy() {
        return new TimePolicy(TIME_FLOWS.get(), TIME_FIXED_TICK.get());
    }

    /**
     * The configured portal frame block, resolved against the block registry.
     * A malformed or unknown id falls back to the stone bricks default, never
     * to air.
     */
    public static Block frameBlock() {
        String raw = PORTAL_FRAME_BLOCK.get();
        ResourceLocation id = raw == null ? null : ResourceLocation.tryParse(raw.trim());
        if (id == null) {
            return Blocks.STONE_BRICKS;
        }
        Block block = BuiltInRegistries.BLOCK.get(id);
        return block == null || block == Blocks.AIR ? Blocks.STONE_BRICKS : block;
    }

    /** Where an exit portal sends the player (`entry_portal` or `world_spawn`). */
    public static org.bitwisemadness.infinitedungeonapi.profile.PortalReturnMode portalReturnMode() {
        return org.bitwisemadness.infinitedungeonapi.profile.PortalReturnMode.parse(PORTAL_RETURN_MODE.get());
    }

    /** Whether a destroyed anchor frame is re-formed at its old coordinates. */
    public static boolean reformMissingPortal() {
        return PORTAL_REFORM_MISSING.get();
    }

    /** Which dimensions a dungeon portal may be built in. */
    public static org.bitwisemadness.infinitedungeon.portal.BuildableDimensions portalBuildableDimensions() {
        return new org.bitwisemadness.infinitedungeon.portal.BuildableDimensions(
                org.bitwisemadness.infinitedungeon.portal.BuildableDimensions.parseMode(PORTAL_BUILDABLE_MODE.get()),
                new HashSet<>(PORTAL_BUILDABLE_LIST.get()));
    }

    /** The message a player sees when a portal may not be built here. */
    public static String portalNotAllowed() {
        return PORTAL_NOT_ALLOWED.get();
    }

    /** The message a player sees when a sealed layer transition refuses them. */
    public static String laneSealed() {
        return LANE_SEALED.get();
    }

    /** Whether new portal ignition is allowed at all (admin-fixture mode). */
    public static boolean portalAllowConstruction() {
        return PORTAL_ALLOW_CONSTRUCTION.get();
    }

    /** Whether the tower-entrance building generates as a discoverable entrance. */
    public static boolean towerEntranceEnabled() {
        return TOWER_ENTRANCE_ENABLED.get();
    }

    /** The gametest seam for the toggle (the {@code setBossBarEnabled} pattern). */
    public static void setTowerEntranceEnabled(boolean enabled) {
        TOWER_ENTRANCE_ENABLED.set(enabled);
    }

    /** Whether the tower's portal treatment applies (Piece 3). */
    /** The content serving's base URL for live room fetches, or empty. */
    public static String roomServiceUrl() {
        return ROOM_SERVICE_URL.get();
    }

    /** The gametest seam for the content serving URL. */
    public static void setRoomServiceUrl(String url) {
        ROOM_SERVICE_URL.set(url);
    }

    public static boolean towerEntrancePortal() {
        return TOWER_ENTRANCE_PORTAL.get();
    }

    /** The gametest seam for the portal toggle. */
    public static void setTowerEntrancePortal(boolean enabled) {
        TOWER_ENTRANCE_PORTAL.set(enabled);
    }

    /** Blocks still breakable inside the dungeon under the adventure lock. */
    public static java.util.Set<String> adventureLockBreakableBlocks() {
        return new HashSet<>(ADVENTURE_BREAKABLE.get());
    }

    /** Whether a fully reclaimed corpse is swept from the dungeon (section 5). */
    public static boolean corpseDespawnWhenEmpty() {
        return CORPSE_DESPAWN_WHEN_EMPTY.get();
    }

    /** The fewest floors a layer may field (plan section 3; default 5). */
    public static int floorsPerLayerMin() {
        return FLOORS_PER_LAYER_MIN.get();
    }

    /** The most floors a layer may field (plan section 3; default 10). */
    public static int floorsPerLayerMax() {
        return FLOORS_PER_LAYER_MAX.get();
    }

    /** The difficulty curve's origin value (plan section 7; default 0). */
    public static double difficultyBase() {
        return DIFFICULTY_BASE.get();
    }

    /** The per-floor difficulty increment (plan section 7; default 0.15). */
    public static double difficultyLinearPerFloor() {
        return DIFFICULTY_LINEAR_PER_FLOOR.get();
    }

    /** The per-layer squared difficulty increment (plan section 7; default 0.05). */
    public static double difficultyQuadraticPerLayer() {
        return DIFFICULTY_QUADRATIC_PER_LAYER.get();
    }

    /** Extra loot count per point of D (issue #51; default 0.05). */
    public static double lootQuantityPerPoint() {
        return LOOT_QUANTITY_PER_POINT.get();
    }

    /** Per-point rare-entry share (issue #51; default 0.02). */
    public static double lootQualityPerPoint() {
        return LOOT_QUALITY_PER_POINT.get();
    }

    /** The magicule curve's origin value (plan section 7; default 0). */
    public static double magiculeBase() {
        return MAGICULE_BASE.get();
    }

    /** The per-floor magicule increment (plan section 7; default 0.1). */
    public static double magiculeLinearPerFloor() {
        return MAGICULE_LINEAR_PER_FLOOR.get();
    }

    /** The per-layer squared magicule increment (plan section 7; default 0.04). */
    public static double magiculeQuadraticPerLayer() {
        return MAGICULE_QUADRATIC_PER_LAYER.get();
    }

    /** Whether ambient magicule particles render (plan section 7; default on). */
    public static boolean magiculeParticles() {
        return MAGICULE_PARTICLES.get();
    }

    /** Particles per emission round per point of concentration (default 1.0). */
    public static double magiculeParticleDensity() {
        return MAGICULE_PARTICLE_DENSITY.get();
    }

    /** The optional particle tint as RRGGBB hex, empty for the default look. */
    public static String magiculeParticleTint() {
        return MAGICULE_PARTICLE_TINT.get();
    }

    /** The density curve's origin value (plan section 7; default 0). */
    public static double densityBase() {
        return DENSITY_BASE.get();
    }

    /** The per-floor density increment (plan section 7; default 0.1). */
    public static double densityLinearPerFloor() {
        return DENSITY_LINEAR_PER_FLOOR.get();
    }

    /** The per-layer squared density increment (plan section 7; default 0.03). */
    public static double densityQuadraticPerLayer() {
        return DENSITY_QUADRATIC_PER_LAYER.get();
    }

    /** Points-to-multiplier conversion for spawn targets (plan section 7; default 0.5). */
    public static double densityPerPoint() {
        return DENSITY_PER_POINT.get();
    }

    /** The absolute per-chunk spawn-target clamp (plan section 7; default 24). */
    public static int densityMaxPerChunk() {
        return DENSITY_MAX_PER_CHUNK.get();
    }

    /** The baseline ambient attempts per chunk area (plan section 9; default 4.0). */
    public static double spawnsBaseAttempts() {
        return SPAWNS_BASE_ATTEMPTS.get();
    }

    /** Ticks between ambient spawn attempts at a chunk (plan section 9; default 400). */
    public static int spawnAttemptInterval() {
        return SPAWNS_ATTEMPT_INTERVAL.get();
    }

    /** The player-proximity requirement for ambient spawns (plan section 9; default 128). */
    public static int spawnPlayerRange() {
        return SPAWNS_PLAYER_RANGE.get();
    }

    /** Whether natural spawns must land inside dungeon interiors (issue #254; default on). */
    public static boolean spawnsInteriorOnly() {
        return SPAWNS_INTERIOR_ONLY.get();
    }

    /**
     * Flips the interior-only toggle through the real config value (issue
     * #254). Called by the gametests, which need both states provable without
     * a config file edit - the {@code setBossBarEnabled} seam's pattern.
     */
    public static void setSpawnsInteriorOnly(boolean interiorOnly) {
        SPAWNS_INTERIOR_ONLY.set(interiorOnly);
    }

    /** Each elevation source's additive amount (plan section 7; default 2.0). */
    public static double structureElevationAmount() {
        return STRUCTURE_ELEVATION_AMOUNT.get();
    }

    /** Each elevation source's radius in blocks (plan section 7; default 16.0). */
    public static double structureElevationRadius() {
        return STRUCTURE_ELEVATION_RADIUS.get();
    }

    /** Spawn stat multiplier per curve point (plan section 7; default 1.0). */
    public static double difficultyStatMultiplierPerPoint() {
        return DIFFICULTY_STAT_MULTIPLIER_PER_POINT.get();
    }

    /** The party presence radius around a spawn (plan section 8; default 32). */
    public static int partyRadius() {
        return PARTY_RADIUS.get();
    }

    /** The per-additional-member spawn multiplier increment (plan section 8; default 0.5). */
    public static double partyPerMemberMultiplier() {
        return PARTY_PER_MEMBER.get();
    }

    /** Whether Tensura's magicule-specific attributes scale with M (plan section 7; default on). */
    public static boolean magiculeTensuraAttributeScaling() {
        return MAGICULE_TENSURA_ATTRIBUTE_SCALING.get();
    }
}
