package com.aetherianartificer.abouttime.compat.pheno;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class PhenoBridge {
    private static final String PHENO_MOD_ID = "pheno";

    private PhenoBridge() {}

    public static void tryRegister() {
        if (!ModCompat.isLoaded(PHENO_MOD_ID)) return;
        try {
            Class<?> conditionsClass = Class.forName("com.aetherianartificer.pheno.condition.Conditions");
            Class<?> conditionTypeIface = Class.forName("com.aetherianartificer.pheno.condition.ConditionType");
            Class<?> conditionIface = Class.forName("com.aetherianartificer.pheno.condition.Condition");
            Method register = conditionsClass.getMethod("register", conditionTypeIface);

            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "pheno:weekday",
                    PhenoBridge::parseWeekday));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "pheno:season",
                    PhenoBridge::parseSeason));
            register.invoke(null, proxyConditionType(conditionTypeIface, conditionIface, "abouttime:calendar_event",
                    PhenoBridge::parseCalendarEvent));
            AboutTime.LOGGER.info("[Compat] Registered About Time condition types with standalone Pheno");
        } catch (Throwable t) {
            AboutTime.LOGGER.debug("[Compat] Pheno reflective bridge skipped: {}", t.getMessage());
        }
    }

    @FunctionalInterface
    private interface ConditionParser {
        java.util.function.Predicate<ServerLevel> parse(JsonObject json);
    }

    private static Object proxyConditionType(Class<?> conditionTypeIface, Class<?> conditionIface,
                                             String key, ConditionParser parser) {
        return Proxy.newProxyInstance(
                conditionTypeIface.getClassLoader(),
                new Class<?>[]{conditionTypeIface},
                (proxy, method, args) -> switch (method.getName()) {
                    case "key" -> key;
                    case "parse" -> {
                        java.util.function.Predicate<ServerLevel> pred = parser.parse((JsonObject) args[0]);
                        yield Proxy.newProxyInstance(
                                conditionIface.getClassLoader(),
                                new Class<?>[]{conditionIface},
                                (cp, cm, ca) -> {
                                    if (!"test".equals(cm.getName()) || ca == null || ca.length == 0) return false;
                                    Object ctx = ca[0];
                                    Method levelMethod = ctx.getClass().getMethod("level");
                                    Object levelObj = levelMethod.invoke(ctx);
                                    return (levelObj instanceof ServerLevel sl) && pred.test(sl);
                                });
                    }
                    default -> null;
                });
    }

    private static java.util.function.Predicate<ServerLevel> parseWeekday(JsonObject json) {
        Set<Integer> days = new LinkedHashSet<>();
        JsonElement dayEl = json.get("day");
        if (dayEl != null) {
            if (dayEl.isJsonPrimitive()) days.add(dayEl.getAsInt());
            else if (dayEl.isJsonArray()) {
                for (JsonElement e : dayEl.getAsJsonArray()) if (e.isJsonPrimitive()) days.add(e.getAsInt());
            }
        }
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

    private static java.util.function.Predicate<ServerLevel> parseSeason(JsonObject json) {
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

    private static java.util.function.Predicate<ServerLevel> parseCalendarEvent(JsonObject json) {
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

    private static List<String> readStrings(JsonElement el) {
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
