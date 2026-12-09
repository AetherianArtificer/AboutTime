package com.aetherianartificer.abouttime.compat.colony;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarEventJsonLoader;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Optional soft-compatibility bridge for Townstead (via its stable TownsteadApiV1 surface).
 * Uses reflection so About Time has zero hard dependency on Townstead:
 * - Pulls real villager birth dates & ages from TownsteadApiV1.villagers().snapshot(entity)
 * - Surfaces village Founder's Day anniversaries from TownsteadApiV1.villages().all(level)
 * - Surfaces Chronicle wedding anniversaries & major village milestones from TownsteadApiV1.chronicles()
 * - Automatically detects legacy Townstead (< 0.9) calendar presence to avoid block/data conflicts
 */
public final class TownsteadBridge {
    private static final String MOD_ID = "townstead";
    private static final String SOURCE_ID = "abouttime:townstead";
    private static final ResourceLocation LEGACY_CALENDAR_BLOCK = DataPackLang.rl(MOD_ID, "calendar");
    private static final int COLOR_ANNIVERSARY = 0xE882A4;
    private static final int COLOR_FOUNDERS_DAY = 0xE6B44C;
    private static final int COLOR_CHRONICLE = 0x9FB7D4;

    private static volatile boolean resolved;
    @Nullable private static Object apiInstance;
    @Nullable private static Object villagersApi;
    @Nullable private static Object villagesApi;
    @Nullable private static Object chroniclesApi;
    @Nullable private static Method villagerSnapshotMethod;
    @Nullable private static Method villagesAllMethod;
    @Nullable private static Method chroniclesRecentMethod;

    private TownsteadBridge() {}

    public static boolean isLoaded() {
        return ModCompat.isLoaded(MOD_ID);
    }

    /**
     * True when an older Townstead (< 0.9) that still ships its own townstead:calendar block is installed.
     * On Townstead 0.9+, Townstead removes its legacy block and delegates to About Time's API, while
     * About Time's registry alias migrates existing townstead:calendar blocks seamlessly.
     */
    public static boolean hasLegacyCalendar() {
        return isLoaded() && BuiltInRegistries.BLOCK.containsKey(LEGACY_CALENDAR_BLOCK);
    }

    public static void tryRegister() {
        if (!isLoaded()) return;
        ensureResolved();
        if (apiInstance == null) return;
        CalendarMarkers.registerProvider(SOURCE_ID, TownsteadBridge::collectMonthMarkers);
        AboutTime.LOGGER.info("[Compat] Registered Townstead birthdays, Founder's Days, and Chronicle markers (legacyCalendar={})",
                hasLegacyCalendar());
    }

    private static List<CalendarMarker> collectMonthMarkers(MinecraftServer server, int year, int monthIndex) {
        if (server == null || !isLoaded()) return List.of();
        ensureResolved();
        if (apiInstance == null) return List.of();

        List<CalendarMarker> out = new ArrayList<>();
        CalendarDate today = AboutTimeCalendar.today(server);
        if (today == CalendarDate.UNKNOWN) return out;
        long todayWorldDay = AboutTimeCalendar.worldDay(server);

        if (AboutTimeSettings.villagerBirthdays()) {
            collectVillagerBirthdays(server, today, todayWorldDay, year, monthIndex, out);
        }
        collectVillageFoundersDays(server, year, monthIndex, out);
        collectChronicleMarkers(server, year, monthIndex, out);
        return out;
    }

    private static void collectVillagerBirthdays(MinecraftServer server, CalendarDate today, long todayWorldDay,
                                                 int year, int monthIndex, List<CalendarMarker> out) {
        if (villagersApi == null || villagerSnapshotMethod == null) return;
        Set<UUID> seen = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!seen.add(entity.getUUID())) continue;
                try {
                    Object optObj = villagerSnapshotMethod.invoke(villagersApi, entity);
                    if (!(optObj instanceof Optional<?> opt) || opt.isEmpty()) continue;
                    Object snap = opt.get();

                    if (Boolean.TRUE.equals(invokeNoArg(snap, "player"))) continue;
                    Object ageDaysObj = invokeNoArg(snap, "biologicalAgeDays");
                    if (!(ageDaysObj instanceof Number ageNum)) continue;
                    long bioAgeDays = ageNum.longValue();
                    if (bioAgeDays < 0L) continue;

                    long birthWorldDay = todayWorldDay - bioAgeDays;
                    CalendarDate dob = AboutTimeCalendar.dateOf(server, birthWorldDay);
                    if (dob == CalendarDate.UNKNOWN || dob.monthIndex() != monthIndex) continue;

                    String name = stringOrEmpty(invokeNoArg(snap, "name"));
                    if (name.isEmpty()) name = entity.getDisplayName().getString();
                    boolean ageless = Boolean.TRUE.equals(invokeNoArg(snap, "ageless"))
                            || Boolean.TRUE.equals(invokeNoArg(snap, "immortal"));
                    int apparentYears = intOrZero(invokeNoArg(snap, "apparentAgeYears"));
                    int turning = apparentYears + Math.max(0, year - today.year());

                    Component title = Component.translatableWithFallback(
                            "abouttime.marker.birthday", "%s's Birthday", name);
                    Component desc = (!ageless && turning > 0)
                            ? Component.translatableWithFallback("abouttime.marker.birthday_age", "Turning %s", turning)
                            : Component.empty();

                    out.add(CalendarMarker.fromComponents(
                            "townstead:birthday:" + entity.getUUID(),
                            SOURCE_ID,
                            "birthday",
                            title,
                            desc,
                            "minecraft:cake",
                            CalendarEventJsonLoader.defaultColorFor("birthday"),
                            year, monthIndex, dob.dayOfMonth(),
                            false
                    ));
                } catch (Throwable ignored) {}
            }
        }
    }

    private static void collectVillageFoundersDays(MinecraftServer server, int year, int monthIndex,
                                                   List<CalendarMarker> out) {
        if (villagesApi == null || villagesAllMethod == null) return;
        Set<String> seenIds = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            try {
                Object listObj = villagesAllMethod.invoke(villagesApi, level);
                if (!(listObj instanceof Collection<?> villages)) continue;
                for (Object v : villages) {
                    Object idObj = invokeNoArg(v, "id");
                    String idStr = idObj != null ? idObj.toString() : "";
                    if (idStr.isEmpty() || !seenIds.add(idStr)) continue;

                    Object estObj = invokeNoArg(v, "establishedWorldDay");
                    if (!(estObj instanceof Number estNum)) continue;
                    long estDay = estNum.longValue();
                    if (estDay <= 0L) continue;

                    CalendarDate founded = AboutTimeCalendar.dateOf(server, estDay);
                    if (founded == CalendarDate.UNKNOWN || founded.monthIndex() != monthIndex) continue;
                    if (year < founded.year()) continue;

                    String name = stringOrEmpty(invokeNoArg(v, "name"));
                    if (name.isEmpty()) continue;

                    int yearsSince = year - founded.year();
                    Component title = Component.translatableWithFallback(
                            "abouttime.marker.founders_day", "%s Founder's Day", name);
                    Component desc = yearsSince > 0
                            ? Component.translatableWithFallback("abouttime.marker.founders_day_years",
                            "Celebrating %s years since founding", yearsSince)
                            : Component.translatableWithFallback("abouttime.marker.founded_here",
                            "Established on this day");

                    out.add(CalendarMarker.fromComponents(
                            "townstead:founded:" + idStr,
                            SOURCE_ID,
                            "holiday",
                            title,
                            desc,
                            "minecraft:bell",
                            COLOR_FOUNDERS_DAY,
                            year, monthIndex, founded.dayOfMonth(),
                            false
                    ));
                }
            } catch (Throwable ignored) {}
        }
    }

    private static void collectChronicleMarkers(MinecraftServer server, int year, int monthIndex,
                                                List<CalendarMarker> out) {
        if (chroniclesApi == null || chroniclesRecentMethod == null) return;
        try {
            Predicate<Object> acceptAll = e -> true;
            Object listObj = chroniclesRecentMethod.invoke(chroniclesApi, acceptAll, 128);
            if (!(listObj instanceof Collection<?> events)) return;

            Set<Long> seenEvents = new HashSet<>();
            for (Object ev : events) {
                Object idObj = invokeNoArg(ev, "eventId");
                long eventId = idObj instanceof Number n ? n.longValue() : -1L;
                if (eventId < 0L || !seenEvents.add(eventId)) continue;

                Object dayObj = invokeNoArg(ev, "worldDay");
                if (!(dayObj instanceof Number dn)) continue;
                CalendarDate evDate = AboutTimeCalendar.dateOf(server, dn.longValue());
                if (evDate == CalendarDate.UNKNOWN || evDate.monthIndex() != monthIndex) continue;

                String templateId = stringOrEmpty(invokeNoArg(ev, "templateId")).toLowerCase(Locale.ROOT);
                String category = stringOrEmpty(invokeNoArg(ev, "category")).toLowerCase(Locale.ROOT);
                String reach = stringOrEmpty(invokeNoArg(ev, "reach")).toLowerCase(Locale.ROOT);
                boolean kept = Boolean.TRUE.equals(invokeNoArg(ev, "kept"));
                float magnitude = invokeNoArg(ev, "magnitude") instanceof Number mn ? mn.floatValue() : 0f;

                boolean isMarriage = templateId.contains("marriage") || templateId.contains("wedding")
                        || category.contains("marriage") || category.contains("wedding");

                if (isMarriage && year >= evDate.year()) {
                    List<String> names = nonWitnessParticipantNames(ev);
                    Component title = names.size() >= 2
                            ? Component.translatableWithFallback("abouttime.marker.wedding_anniversary_pair",
                            "%s & %s's Anniversary", names.get(0), names.get(1))
                            : Component.translatableWithFallback("abouttime.marker.wedding_anniversary",
                            "Wedding Anniversary");
                    int years = year - evDate.year();
                    Component desc = years > 0
                            ? Component.translatableWithFallback("abouttime.marker.anniversary_years",
                            "Year %s anniversary", years)
                            : Component.translatableWithFallback("abouttime.marker.wedding_day",
                            "Wedding Day");

                    out.add(CalendarMarker.fromComponents(
                            "townstead:wedding:" + eventId,
                            SOURCE_ID,
                            "anniversary",
                            title,
                            desc,
                            "minecraft:poppy",
                            COLOR_ANNIVERSARY,
                            year, monthIndex, evDate.dayOfMonth(),
                            false
                    ));
                } else if (kept && magnitude >= 0.7f && evDate.year() == year
                        && ("village".equals(reach) || "world".equals(reach))) {
                    String label = prettifyTemplate(templateId.isEmpty() ? category : templateId);
                    if (label.isEmpty()) continue;
                    out.add(CalendarMarker.fromComponents(
                            "townstead:chronicle:" + eventId,
                            SOURCE_ID,
                            "chronicle",
                            Component.literal(label),
                            Component.translatableWithFallback("abouttime.marker.chronicle_event", "Village Chronicle"),
                            "minecraft:writable_book",
                            COLOR_CHRONICLE,
                            year, monthIndex, evDate.dayOfMonth(),
                            false
                    ));
                }
            }
        } catch (Throwable ignored) {}
    }

    private static List<String> nonWitnessParticipantNames(Object chronicleEvent) {
        List<String> names = new ArrayList<>();
        Object listObj = invokeNoArg(chronicleEvent, "participants");
        if (!(listObj instanceof Collection<?> parts)) return names;
        for (Object p : parts) {
            if (Boolean.TRUE.equals(invokeNoArg(p, "isWitness"))) continue;
            String name = stringOrEmpty(invokeNoArg(p, "displayName"));
            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    private static String prettifyTemplate(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        int colon = raw.indexOf(':');
        String s = colon >= 0 ? raw.substring(colon + 1) : raw;
        int slash = s.lastIndexOf('/');
        if (slash >= 0) s = s.substring(slash + 1);
        s = s.replace('_', ' ').replace('-', ' ').trim();
        if (s.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(s.length());
        boolean cap = true;
        for (char c : s.toCharArray()) {
            if (c == ' ') { cap = true; sb.append(c); }
            else if (cap) { sb.append(Character.toUpperCase(c)); cap = false; }
            else sb.append(c);
        }
        return sb.toString();
    }

    @Nullable
    private static Object invokeNoArg(Object target, String methodName) {
        if (target == null) return null;
        try {
            Method m = target.getClass().getMethod(methodName);
            return m.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String stringOrEmpty(@Nullable Object o) {
        return o instanceof String s ? s : "";
    }

    private static int intOrZero(@Nullable Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private static void ensureResolved() {
        if (resolved) return;
        synchronized (TownsteadBridge.class) {
            if (resolved) return;
            try {
                Class<?> apiClass = Class.forName("com.aetherianartificer.townstead.api.v1.TownsteadApiV1");
                apiInstance = apiClass.getMethod("get").invoke(null);
                if (apiInstance != null) {
                    villagersApi = apiClass.getMethod("villagers").invoke(apiInstance);
                    villagesApi = apiClass.getMethod("villages").invoke(apiInstance);
                    chroniclesApi = apiClass.getMethod("chronicles").invoke(apiInstance);

                    if (villagersApi != null) {
                        Class<?> villagersIface = Class.forName("com.aetherianartificer.townstead.api.v1.VillagersApi");
                        villagerSnapshotMethod = villagersIface.getMethod("snapshot", Entity.class);
                    }
                    if (villagesApi != null) {
                        Class<?> villagesIface = Class.forName("com.aetherianartificer.townstead.api.v1.VillagesApi");
                        villagesAllMethod = villagesIface.getMethod("all", ServerLevel.class);
                    }
                    if (chroniclesApi != null) {
                        Class<?> chroniclesIface = Class.forName("com.aetherianartificer.townstead.api.v1.ChroniclesApi");
                        chroniclesRecentMethod = chroniclesIface.getMethod("recent", Predicate.class, int.class);
                    }
                }
            } catch (Throwable t) {
                AboutTime.LOGGER.debug("[Compat] TownsteadApiV1 unavailable: {}", t.toString());
                apiInstance = null;
            } finally {
                resolved = true;
            }
        }
    }
}
