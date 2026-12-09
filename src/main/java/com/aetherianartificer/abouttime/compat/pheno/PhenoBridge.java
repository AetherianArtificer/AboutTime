package com.aetherianartificer.abouttime.compat.pheno;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.LeapRule;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.time.DayPhase;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.LunarEvents;
import com.aetherianartificer.abouttime.time.MoonPhase;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class PhenoBridge {
    private static final String PHENO_MOD_ID = "pheno";

    private PhenoBridge() {}

    public static void tryRegister() {
        if (!ModCompat.isLoaded(PHENO_MOD_ID)) return;
        try {
            Class<?> registryClass = resolveRegistryClass();
            Class<?> conditionTypeIface = Class.forName("com.aetherianartificer.pheno.condition.ConditionType");
            Class<?> conditionIface = Class.forName("com.aetherianartificer.pheno.condition.Condition");
            Method register = registryClass.getMethod("register", conditionTypeIface);

            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "pheno:weekday",
                    PhenoBridge::parseWeekday));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "pheno:season",
                    PhenoBridge::parseSeason));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:calendar_event",
                    PhenoBridge::parseCalendarEvent));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:moon_phase",
                    PhenoBridge::parseMoonPhase));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:day_phase",
                    PhenoBridge::parseDayPhase));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:month",
                    PhenoBridge::parseMonth));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:leap_day",
                    PhenoBridge::parseLeapDay));
            AboutTime.LOGGER.info("[Compat] Registered 7 About Time condition types with standalone Pheno");
        } catch (Throwable t) {
            AboutTime.LOGGER.warn("[Compat] Pheno reflective bridge skipped: {}", t.toString());
        }
    }

    private static Class<?> resolveRegistryClass() throws ClassNotFoundException {
        try {
            return Class.forName("com.aetherianartificer.pheno.condition.ConditionTypes");
        } catch (ClassNotFoundException ignored) {
            return Class.forName("com.aetherianartificer.pheno.condition.Conditions");
        }
    }

    @FunctionalInterface
    private interface ConditionParser {
        Predicate<ServerLevel> parse(JsonObject json);
    }

    private static Object proxyConditionType(Class<?> conditionTypeIface, Class<?> conditionIface,
                                             String key, ConditionParser parser) {
        return Proxy.newProxyInstance(
                conditionTypeIface.getClassLoader(),
                new Class<?>[]{conditionTypeIface},
                (proxy, method, args) -> switch (method.getName()) {
                    case "key" -> key;
                    case "parse" -> {
                        Predicate<ServerLevel> pred = parser.parse((JsonObject) args[0]);
                        yield proxyCondition(conditionIface, key, pred);
                    }
                    case "toString" -> "AboutTimeConditionType[" + key + "]";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
    }

    private static Object proxyCondition(Class<?> conditionIface, String key, Predicate<ServerLevel> pred) {
        return Proxy.newProxyInstance(
                conditionIface.getClassLoader(),
                new Class<?>[]{conditionIface},
                (cp, cm, ca) -> switch (cm.getName()) {
                    case "test" -> {
                        if (ca == null || ca.length == 0 || ca[0] == null) yield false;
                        Object ctx = ca[0];
                        Method levelMethod = ctx.getClass().getMethod("level");
                        Object levelObj = levelMethod.invoke(ctx);
                        yield (levelObj instanceof ServerLevel sl) && pred.test(sl);
                    }
                    case "supportsSubject" -> false;
                    case "negate" -> proxyCondition(conditionIface, "!" + key, pred.negate());
                    case "toString" -> "AboutTimeCondition[" + key + "]";
                    case "hashCode" -> System.identityHashCode(cp);
                    case "equals" -> cp == ca[0];
                    default -> null;
                });
    }

    private static Predicate<ServerLevel> parseWeekday(JsonObject json) {
        Set<Integer> days = readInts(json.get("day"));
        Set<String> names = new LinkedHashSet<>();
        for (String s : readStrings(json.get("name"))) names.add(s.toLowerCase(Locale.ROOT));
        boolean first = GsonHelper.getAsBoolean(json, "first", false);
        boolean last = GsonHelper.getAsBoolean(json, "last", false);

        return level -> {
            MinecraftServer server = level.getServer();
            CalendarDate today = AboutTimeCalendar.today(server);
            if (today == null || today == CalendarDate.UNKNOWN) return false;
            int dow = today.dayOfWeek();
            if (days.contains(dow)) return true;
            CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
            int perWeek = profile == null ? 7 : profile.daysPerWeek();
            if (first && dow == 0) return true;
            if (last && dow == perWeek - 1) return true;
            if (!names.isEmpty() && profile != null && profile.weekdays() != null
                    && dow >= 0 && dow < profile.weekdays().size()) {
                WeekdayDef def = profile.weekdays().get(dow);
                if (def != null) {
                    String ln = def.longName() == null ? "" : def.longName().getString().toLowerCase(Locale.ROOT);
                    String sn = def.shortName() == null ? "" : def.shortName().getString().toLowerCase(Locale.ROOT);
                    return names.contains(ln) || names.contains(sn);
                }
            }
            return false;
        };
    }

    private static Predicate<ServerLevel> parseSeason(JsonObject json) {
        Set<Season> wanted = EnumSet.noneOf(Season.class);
        for (String raw : readStrings(json.get("season"))) {
            try { wanted.add(Season.valueOf(raw.trim().toUpperCase(Locale.ROOT))); }
            catch (IllegalArgumentException ignored) {}
        }
        return level -> {
            if (wanted.isEmpty()) return false;
            CalendarDate today = AboutTimeCalendar.today(level.getServer());
            return today != null && today.season() != null && wanted.contains(today.season());
        };
    }

    private static Predicate<ServerLevel> parseCalendarEvent(JsonObject json) {
        Set<String> ids = new LinkedHashSet<>(readStrings(json.get("event")));
        Set<String> categories = new LinkedHashSet<>();
        for (String c : readStrings(json.get("category"))) categories.add(c.toLowerCase(Locale.ROOT));
        return level -> {
            List<CalendarMarker> today = CalendarMarkers.forToday(level.getServer());
            for (CalendarMarker m : today) {
                if (!ids.isEmpty() && ids.contains(m.id())) return true;
                if (!categories.isEmpty() && categories.contains(m.category().toLowerCase(Locale.ROOT))) return true;
            }
            return false;
        };
    }

    private static Predicate<ServerLevel> parseMoonPhase(JsonObject json) {
        Set<MoonPhase> wantedPhases = parseMoonPhaseSet(json.get("phase"));
        Set<String> wantedEvents = new LinkedHashSet<>();
        for (String e : readStrings(json.get("event"))) wantedEvents.add(e.trim().toLowerCase(Locale.ROOT));
        Boolean special = json.has("special") ? GsonHelper.getAsBoolean(json, "special") : null;
        Integer minPower = json.has("min_power") ? GsonHelper.getAsInt(json, "min_power") : null;
        boolean hasAnyConstraint = !wantedPhases.isEmpty() || !wantedEvents.isEmpty()
                || special != null || minPower != null;

        return level -> {
            if (!hasAnyConstraint) return false;
            MoonPhase currentPhase = MoonPhase.forLevel(level);
            Optional<LunarEvent> activeEvent = LunarEvents.active(level);
            int power = LunarEvents.redstonePower(level);
            return matchesMoonCondition(currentPhase, activeEvent, power,
                    wantedPhases, wantedEvents, special, minPower);
        };
    }

    static boolean matchesMoonCondition(MoonPhase currentPhase, Optional<LunarEvent> activeEvent, int redstonePower,
                                        Set<MoonPhase> wantedPhases, Set<String> wantedEvents,
                                        @Nullable Boolean special, @Nullable Integer minPower) {
        if (!wantedPhases.isEmpty() && !wantedPhases.contains(currentPhase)) {
            return false;
        }
        if (!wantedEvents.isEmpty()) {
            String activeId = activeEvent.map(e -> e.id().toLowerCase(Locale.ROOT)).orElse("");
            if (activeId.isEmpty() || !wantedEvents.contains(activeId)) return false;
        }
        if (special != null) {
            boolean isSpecial = activeEvent.map(LunarEvent::special).orElse(false);
            if (isSpecial != special) return false;
        }
        if (minPower != null && redstonePower < minPower) {
            return false;
        }
        return true;
    }

    static Set<MoonPhase> parseMoonPhaseSet(@Nullable JsonElement el) {
        Set<MoonPhase> out = EnumSet.noneOf(MoonPhase.class);
        if (el == null || el.isJsonNull()) return out;
        List<JsonElement> items = new ArrayList<>();
        if (el.isJsonArray()) {
            for (JsonElement e : el.getAsJsonArray()) items.add(e);
        } else {
            items.add(el);
        }
        MoonPhase[] all = MoonPhase.values();
        for (JsonElement item : items) {
            if (!item.isJsonPrimitive()) continue;
            var prim = item.getAsJsonPrimitive();
            if (prim.isNumber()) {
                int idx = prim.getAsInt();
                out.add(all[Math.floorMod(idx, all.length)]);
            } else if (prim.isString()) {
                MoonPhase parsed = parseMoonPhaseToken(prim.getAsString());
                if (parsed != null) out.add(parsed);
            }
        }
        return out;
    }

    @Nullable
    static MoonPhase parseMoonPhaseToken(String raw) {
        if (raw == null) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (norm) {
            case "full", "full_moon" -> MoonPhase.FULL_MOON;
            case "new", "new_moon" -> MoonPhase.NEW_MOON;
            case "waning_gibbous" -> MoonPhase.WANING_GIBBOUS;
            case "last_quarter", "third_quarter" -> MoonPhase.LAST_QUARTER;
            case "waning_crescent" -> MoonPhase.WANING_CRESCENT;
            case "waxing_crescent" -> MoonPhase.WAXING_CRESCENT;
            case "first_quarter" -> MoonPhase.FIRST_QUARTER;
            case "waxing_gibbous" -> MoonPhase.WAXING_GIBBOUS;
            default -> {
                try {
                    yield MoonPhase.valueOf(norm.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ignored) {
                    yield null;
                }
            }
        };
    }

    private static Predicate<ServerLevel> parseDayPhase(JsonObject json) {
        Set<DayPhase> wanted = EnumSet.noneOf(DayPhase.class);
        for (String raw : readStrings(json.get("phase"))) {
            DayPhase p = parseDayPhaseToken(raw);
            if (p != null) wanted.add(p);
        }
        Boolean daytime = json.has("daytime") ? GsonHelper.getAsBoolean(json, "daytime") : null;
        boolean hasConstraint = !wanted.isEmpty() || daytime != null;

        return level -> {
            if (!hasConstraint) return false;
            DayPhase current = DayPhase.fromTimeOfDay(level.getDayTime());
            return matchesDayPhaseCondition(current, wanted, daytime);
        };
    }

    static boolean matchesDayPhaseCondition(DayPhase current, Set<DayPhase> wanted, @Nullable Boolean daytime) {
        if (!wanted.isEmpty() && !wanted.contains(current)) return false;
        if (daytime != null) {
            boolean isDay = current == DayPhase.DAWN || current == DayPhase.MORNING
                    || current == DayPhase.NOON || current == DayPhase.AFTERNOON;
            if (isDay != daytime) return false;
        }
        return true;
    }

    @Nullable
    static DayPhase parseDayPhaseToken(String raw) {
        if (raw == null) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (DayPhase p : DayPhase.values()) {
            if (p.id().equals(norm) || p.name().equalsIgnoreCase(norm)) return p;
        }
        return null;
    }

    private static Predicate<ServerLevel> parseMonth(JsonObject json) {
        Set<Integer> indices = readInts(json.get("month"));
        Set<String> names = new LinkedHashSet<>();
        for (String s : readStrings(json.get("name"))) names.add(s.trim().toLowerCase(Locale.ROOT));
        boolean first = GsonHelper.getAsBoolean(json, "first", false);
        boolean last = GsonHelper.getAsBoolean(json, "last", false);
        boolean hasConstraint = !indices.isEmpty() || !names.isEmpty() || first || last;

        return level -> {
            if (!hasConstraint) return false;
            MinecraftServer server = level.getServer();
            CalendarDate today = AboutTimeCalendar.today(server);
            CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
            return matchesMonthCondition(profile, today, indices, names, first, last);
        };
    }

    static boolean matchesMonthCondition(@Nullable CalendarProfile profile, @Nullable CalendarDate today,
                                         Set<Integer> indices, Set<String> names,
                                         boolean first, boolean last) {
        if (today == null || today == CalendarDate.UNKNOWN) return false;
        int m = today.monthIndex();
        if (indices.contains(m)) return true;
        if (first && m == 1) return true;
        List<MonthDef> months = profile != null ? profile.monthsForYear(today.year()) : List.of();
        if (last && !months.isEmpty() && m == months.size()) return true;
        if (!names.isEmpty() && m >= 1 && m <= months.size()) {
            MonthDef def = months.get(m - 1);
            if (def != null && def.commonName() != null) {
                String resolved = def.commonName().getString().toLowerCase(Locale.ROOT);
                if (names.contains(resolved)) return true;
            }
        }
        return false;
    }

    private static Predicate<ServerLevel> parseLeapDay(JsonObject json) {
        Boolean wantLeapYear = json.has("leap_year") ? GsonHelper.getAsBoolean(json, "leap_year") : null;
        return level -> {
            MinecraftServer server = level.getServer();
            CalendarDate today = AboutTimeCalendar.today(server);
            CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
            if (today == null || today == CalendarDate.UNKNOWN || profile == null) return false;
            if (wantLeapYear != null) {
                return isLeapYear(profile, today.year()) == wantLeapYear;
            }
            return isLeapDay(profile, today);
        };
    }

    static boolean isLeapYear(@Nullable CalendarProfile profile, int year) {
        if (profile == null || profile.leapRules() == null || profile.leapRules().isEmpty()) return false;
        int baseDays = 0;
        for (MonthDef m : profile.months()) baseDays += m.days();
        return profile.daysInYear(year) > baseDays;
    }

    static boolean isLeapDay(@Nullable CalendarProfile profile, @Nullable CalendarDate date) {
        if (profile == null || date == null || date == CalendarDate.UNKNOWN) return false;
        List<LeapRule> rules = profile.leapRules();
        if (rules == null || rules.isEmpty()) return false;

        List<MonthDef> baseMonths = profile.months();
        List<Integer> origDays = new ArrayList<>(baseMonths.size());
        List<Boolean> inserted = new ArrayList<>(baseMonths.size());
        for (MonthDef m : baseMonths) {
            origDays.add(m.days());
            inserted.add(false);
        }

        List<Integer> pendingInserts = new ArrayList<>(0);
        for (LeapRule rule : rules) {
            if (!rule.when().test(date.year())) continue;
            if (rule.action() instanceof LeapRule.InsertMonth ins) {
                pendingInserts.add(ins.afterMonthIndex());
            }
        }
        if (!pendingInserts.isEmpty()) {
            pendingInserts.sort((a, b) -> {
                int ai = a == null ? Integer.MIN_VALUE : a;
                int bi = b == null ? Integer.MIN_VALUE : b;
                return Integer.compare(bi, ai);
            });
            for (Integer after : pendingInserts) {
                if (after == null) {
                    origDays.add(0);
                    inserted.add(true);
                } else {
                    int pos = Math.min(origDays.size(), Math.max(0, after));
                    origDays.add(pos, 0);
                    inserted.add(pos, true);
                }
            }
        }

        int idx = date.monthIndex() - 1;
        if (idx < 0 || idx >= origDays.size()) return false;
        if (inserted.get(idx)) return true;
        return date.dayOfMonth() > origDays.get(idx);
    }

    private static Set<Integer> readInts(@Nullable JsonElement el) {
        Set<Integer> out = new LinkedHashSet<>();
        if (el == null || el.isJsonNull()) return out;
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
            out.add(el.getAsInt());
        } else if (el.isJsonArray()) {
            for (JsonElement e : el.getAsJsonArray()) {
                if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) out.add(e.getAsInt());
            }
        }
        return out;
    }

    private static List<String> readStrings(@Nullable JsonElement el) {
        if (el == null || el.isJsonNull()) return List.of();
        if (el.isJsonPrimitive()) return List.of(el.getAsString());
        if (el.isJsonArray()) {
            List<String> out = new ArrayList<>();
            for (JsonElement e : el.getAsJsonArray()) {
                if (e.isJsonPrimitive()) out.add(e.getAsString());
            }
            return out;
        }
        return List.of();
    }
}
