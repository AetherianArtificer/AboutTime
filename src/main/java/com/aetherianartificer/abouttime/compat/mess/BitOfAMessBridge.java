package com.aetherianartificer.abouttime.compat.mess;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
//? if neoforge {
import net.neoforged.fml.ModList;
//?} else if forge {
/*import net.minecraftforge.fml.ModList;
*///?}

/**
 * Optional soft-compatibility bridge for Bit of a Mess (bitofamess).
 * Uses reflection so About Time has zero hard dependency on Bit of a Mess:
 * - Supplies About Time's active calendar season to Bit of a Mess via MessApiV1.places().setSeasons(...)
 * - Spills matching sand and broken glass shards onto the floor when an Hourglass shatters without Silk Touch
 * - Ages nearby workstations via PlacesApi.ageStation(...) when offline Real-Clock catch-up advances days
 * - Releases airborne dust motes via MessWorld.addAir(...) when a dusty Calendar is wiped clean
 */
public final class BitOfAMessBridge {
    private static final String MOD_ID = "bitofamess";
    private static final String MATERIAL_SAND = "bitofamess:sand";
    private static final String MATERIAL_GLASS_SHARDS = "bitofamess:glass_shards";
    private static final String MATERIAL_DUST = "bitofamess:dust";
    private static final int MAX_CATCHUP_AGE_DAYS = 30;
    private static final int AGING_SCAN_RADIUS_XZ = 12;
    private static final int AGING_SCAN_RADIUS_Y = 5;

    private static final TagKey<Item> TAG_WIPES = TagKey.create(Registries.ITEM, DataPackLang.rl(MOD_ID, "wipes"));
    private static final TagKey<Item> TAG_CLOTH = TagKey.create(Registries.ITEM, DataPackLang.rl(MOD_ID, "cloth"));
    private static final TagKey<Item> TAG_MOPS = TagKey.create(Registries.ITEM, DataPackLang.rl(MOD_ID, "mops"));
    private static final TagKey<Item> TAG_BROOMS = TagKey.create(Registries.ITEM, DataPackLang.rl(MOD_ID, "brooms"));
    private static final TagKey<Item> TAG_SCRUBS = TagKey.create(Registries.ITEM, DataPackLang.rl(MOD_ID, "scrubs"));

    private static volatile boolean resolvedMessWorld;
    @Nullable private static Method messWorldOf;
    @Nullable private static Method messWorldReleased;
    @Nullable private static Method messWorldPour;
    @Nullable private static Method messWorldAddAir;

    private static volatile boolean resolvedPlaces;
    @Nullable private static Class<?> placesApiIface;
    @Nullable private static Object placesApi;
    @Nullable private static Method ageStationMethod;

    private static volatile int pendingCatchupDays = 0;

    private BitOfAMessBridge() {}

    public static boolean isLoaded() {
        try {
            return ModList.get().isLoaded(MOD_ID);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void resetSessionState() {
        pendingCatchupDays = 0;
    }

    public static void tryRegister() {
        if (!isLoaded()) return;
        ensurePlacesApi();
        if (placesApi == null || placesApiIface == null) return;
        try {
            Method setSeasons = placesApiIface.getMethod("setSeasons", String.class, Function.class);
            Function<ServerLevel, Optional<String>> supplier = level -> {
                if (level == null || level.getServer() == null) return Optional.empty();
                CalendarDate today = AboutTimeCalendar.today(level.getServer());
                if (today == CalendarDate.UNKNOWN || today.season() == null) return Optional.empty();
                Season s = today.season();
                return Optional.of(s.name().toLowerCase(Locale.ROOT));
            };
            setSeasons.invoke(placesApi, AboutTime.MOD_ID, supplier);
            AboutTime.LOGGER.info("[Compat] Registered About Time season provider with Bit of a Mess");
        } catch (Throwable t) {
            AboutTime.LOGGER.warn("[Compat] Bit of a Mess season hook unavailable: {}", t.toString());
        }
    }

    /**
     * Called when Real-Clock mode advances days after the world was closed.
     * Ages nearby workstations via {@code PlacesApi.ageStation}; if no players are online yet on tick 1,
     * defers until the first player logs in so their base chunks are loaded.
     */
    public static void onOfflineCatchup(MinecraftServer server, int catchupDays) {
        if (server == null || catchupDays <= 0 || !isLoaded()) return;
        int days = Math.min(MAX_CATCHUP_AGE_DAYS, catchupDays);
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            pendingCatchupDays = Math.min(MAX_CATCHUP_AGE_DAYS, pendingCatchupDays + days);
            return;
        }
        int totalMarked = 0;
        Set<Long> visited = new HashSet<>();
        for (ServerPlayer player : players) {
            totalMarked += ageStationsAround(player.serverLevel(), player.blockPosition(), days, visited);
        }
        if (totalMarked > 0) {
            AboutTime.LOGGER.info("[Compat] Bit of a Mess offline catch-up aged stations ({} days, {} faces marked)",
                    days, totalMarked);
        }
    }

    public static void onPlayerLogin(ServerPlayer player) {
        if (player == null || !isLoaded()) return;
        int days = pendingCatchupDays;
        if (days <= 0) return;
        pendingCatchupDays = 0;
        int marked = ageStationsAround(player.serverLevel(), player.blockPosition(), days, new HashSet<>());
        if (marked > 0) {
            AboutTime.LOGGER.info("[Compat] Bit of a Mess deferred offline catch-up aged stations around {} ({} days, {} faces marked)",
                    player.getGameProfile().getName(), days, marked);
        }
    }

    /** Ages any Bit of a Mess workstations within a bounded box around {@code center}. */
    public static int ageStationsAround(ServerLevel level, BlockPos center, int days, Set<Long> visited) {
        if (level == null || center == null || days <= 0 || !isLoaded()) return 0;
        ensurePlacesApi();
        if (placesApi == null || ageStationMethod == null) return 0;

        int marked = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -AGING_SCAN_RADIUS_XZ; dx <= AGING_SCAN_RADIUS_XZ; dx++) {
            for (int dz = -AGING_SCAN_RADIUS_XZ; dz <= AGING_SCAN_RADIUS_XZ; dz++) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!level.isLoaded(cursor.set(x, center.getY(), z))) continue;
                for (int dy = -AGING_SCAN_RADIUS_Y; dy <= AGING_SCAN_RADIUS_Y; dy++) {
                    int y = center.getY() + dy;
                    if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) continue;
                    cursor.set(x, y, z);
                    long key = cursor.asLong();
                    if (!visited.add(key)) continue;
                    BlockState state = level.getBlockState(cursor);
                    if (isTrivialTerrain(state)) continue;
                    marked += invokeAgeStation(level, cursor.immutable(), days);
                }
            }
        }
        return marked;
    }

    public static int ageStation(ServerLevel level, BlockPos station, int days) {
        if (level == null || station == null || days <= 0 || !isLoaded()) return 0;
        ensurePlacesApi();
        return invokeAgeStation(level, station, days);
    }

    private static int invokeAgeStation(ServerLevel level, BlockPos pos, int days) {
        if (placesApi == null || ageStationMethod == null) return 0;
        try {
            Object res = ageStationMethod.invoke(placesApi, level, pos, days);
            return (res instanceof Number n) ? n.intValue() : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static boolean isTrivialTerrain(BlockState state) {
        return state.isAir()
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.WATER)
                || state.is(Blocks.BEDROCK);
    }

    /** True when {@code stack} is a Bit of a Mess cloth/rag/mop/broom/scrubber or a vanilla sponge/feather. */
    public static boolean isCleaningTool(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !isLoaded()) return false;
        return stack.is(TAG_WIPES)
                || stack.is(TAG_CLOTH)
                || stack.is(TAG_MOPS)
                || stack.is(TAG_BROOMS)
                || stack.is(TAG_SCRUBS)
                || stack.is(Items.SPONGE)
                || stack.is(Items.WET_SPONGE)
                || stack.is(Items.FEATHER);
    }

    /** Releases a small puff of Bit of a Mess dust motes when wiping a dusty Calendar clean. */
    public static void puffCalendarDust(ServerLevel level, BlockPos pos, float dustAmount) {
        if (level == null || pos == null || dustAmount <= 0.01f || !isLoaded()) return;
        ensureMessWorldMethods();
        if (messWorldOf == null || messWorldAddAir == null) return;
        try {
            Object world = messWorldOf.invoke(null, level);
            if (world == null) return;
            float amount = Math.max(1.5f, Math.min(10.0f, dustAmount * 8.0f));
            messWorldAddAir.invoke(world, MATERIAL_DUST, Vec3.atCenterOf(pos), amount);
        } catch (Throwable t) {
            AboutTime.LOGGER.debug("Bit of a Mess dust puff failed: {}", t.toString());
        }
    }

    public static void spillBrokenHourglass(ServerLevel level, BlockPos pos, BlockState state, ResourceLocation sandBlockId) {
        if (level == null || pos == null || state == null || !isLoaded()) return;
        ensureMessWorldMethods();
        if (messWorldOf == null) return;
        try {
            Object world = messWorldOf.invoke(null, level);
            if (world == null) return;

            String sandVariant = sandMaterialFor(sandBlockId);
            long seed = pos.asLong() * 31L + Block.getId(state);

            if (messWorldReleased != null) {
                messWorldReleased.invoke(world, sandVariant, MATERIAL_GLASS_SHARDS, pos, state, 28.0f, 0.45f, seed);
            }
            if (messWorldPour != null) {
                Vec3 center = Vec3.atCenterOf(pos);
                messWorldPour.invoke(world, sandVariant, center, 1.4f);
            }
        } catch (Throwable t) {
            AboutTime.LOGGER.debug("Bit of a Mess hourglass spill failed: {}", t.toString());
        }
    }

    static String sandMaterialFor(@Nullable ResourceLocation sandBlockId) {
        if (sandBlockId == null || "minecraft:sand".equals(sandBlockId.toString())) {
            return MATERIAL_SAND;
        }
        return MATERIAL_SAND + "|block:" + sandBlockId;
    }

    private static void ensurePlacesApi() {
        if (resolvedPlaces) return;
        synchronized (BitOfAMessBridge.class) {
            if (resolvedPlaces) return;
            try {
                Class<?> apiClass = Class.forName("com.aetherianartificer.bitofamess.api.v1.MessApiV1");
                Class<?> placesClass = Class.forName("com.aetherianartificer.bitofamess.api.v1.PlacesApi");
                Object api = apiClass.getMethod("get").invoke(null);
                if (api != null) {
                    Object places = apiClass.getMethod("places").invoke(api);
                    placesApiIface = placesClass;
                    placesApi = places;
                    if (places != null) {
                        try {
                            ageStationMethod = placesClass.getMethod("ageStation",
                                    ServerLevel.class, BlockPos.class, int.class);
                        } catch (NoSuchMethodException ignored) {
                            ageStationMethod = null;
                        }
                    }
                }
            } catch (Throwable t) {
                AboutTime.LOGGER.warn("[Compat] Bit of a Mess MessApiV1 unavailable: {}", t.toString());
            } finally {
                resolvedPlaces = true;
            }
        }
    }

    private static void ensureMessWorldMethods() {
        if (resolvedMessWorld) return;
        synchronized (BitOfAMessBridge.class) {
            if (resolvedMessWorld) return;
            try {
                Class<?> worldClass = Class.forName("com.aetherianartificer.bitofamess.world.MessWorld");
                messWorldOf = worldClass.getMethod("of", ServerLevel.class);
                messWorldReleased = worldClass.getMethod("released",
                        String.class, String.class, BlockPos.class, BlockState.class, float.class, float.class, long.class);
                messWorldPour = worldClass.getMethod("pour", String.class, Vec3.class, float.class);
                try {
                    messWorldAddAir = worldClass.getMethod("addAir", String.class, Vec3.class, float.class);
                } catch (NoSuchMethodException ignored) {
                    messWorldAddAir = null;
                }
            } catch (Throwable t) {
                AboutTime.LOGGER.debug("Bit of a Mess MessWorld spill API unavailable: {}", t.toString());
            } finally {
                resolvedMessWorld = true;
            }
        }
    }
}
