package com.aetherianartificer.abouttime.events;

import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.LeapEngine;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CalendarMarkers {

    @FunctionalInterface
    public interface Provider {
        List<CalendarMarker> markersForMonth(MinecraftServer server, int year, int monthIndex);
    }

    private static final Map<String, Provider> PROVIDERS = new ConcurrentHashMap<>();

    static {
        registerProvider("abouttime:holidays", CalendarMarkers::resolveDataDrivenHolidays);
    }

    private CalendarMarkers() {}

    public static void registerProvider(String sourceId, Provider provider) {
        if (sourceId != null && !sourceId.isBlank() && provider != null) {
            PROVIDERS.put(sourceId, provider);
        }
    }

    public static void unregisterProvider(String sourceId) {
        if (sourceId != null) PROVIDERS.remove(sourceId);
    }

    public static List<CalendarMarker> forMonth(MinecraftServer server, int year, int monthIndex) {
        return forMonth(server, year, monthIndex, "");
    }

    private static List<CalendarMarker> forMonth(MinecraftServer server, int year, int monthIndex, String skippedSource) {
        if (server == null) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        for (Map.Entry<String, Provider> entry : PROVIDERS.entrySet()) {
            if (entry.getKey().equals(skippedSource)) continue;
            try {
                List<CalendarMarker> list = entry.getValue().markersForMonth(server, year, monthIndex);
                if (list != null) out.addAll(list);
            } catch (Throwable ignored) {}
        }
        return out;
    }

    public static List<CalendarMarker> forDay(MinecraftServer server, int year, int monthIndex, int dayOfMonth) {
        List<CalendarMarker> month = forMonth(server, year, monthIndex);
        if (month.isEmpty()) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        for (CalendarMarker m : month) {
            if (m.dayOfMonth() == dayOfMonth) out.add(m);
        }
        return out;
    }

    public static List<CalendarMarker> forToday(MinecraftServer server) {
        if (server == null) return List.of();
        CalendarDate today = AboutTimeCalendar.today(server);
        if (today == CalendarDate.UNKNOWN) return List.of();
        return forDay(server, today.year(), today.monthIndex(), today.dayOfMonth());
    }

    public static List<CalendarMarker> forCurrentYear(MinecraftServer server, String skippedSource) {
        if (server == null) return List.of();
        CalendarDate today = AboutTimeCalendar.today(server);
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        if (today == CalendarDate.UNKNOWN || profile == null) return List.of();
        int year = today.year();
        int monthCount = profile.monthsForYear(year).size();
        List<CalendarMarker> out = new ArrayList<>();
        for (int m = 1; m <= monthCount; m++) {
            out.addAll(forMonth(server, year, m, skippedSource));
        }
        return out;
    }

    private static List<CalendarMarker> resolveDataDrivenHolidays(MinecraftServer server, int year, int monthIndex) {
        List<CalendarEventDef> defs = CalendarEventRegistry.all();
        if (defs.isEmpty()) return List.of();
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        if (profile == null) return List.of();
        List<MonthDef> yearMonths = profile.monthsForYear(year);
        if (monthIndex < 1 || monthIndex > yearMonths.size()) return List.of();
        int daysInMonth = yearMonths.get(monthIndex - 1).days();
        long firstDayWorld = AboutTimeCalendar.worldDayForDate(server, year, monthIndex, 1);
        int dpw = Math.max(1, profile.daysPerWeek());
        int weekdayOffset = AboutTimeCalendar.weekdayOffset(server, profile, AboutTimeCalendar.epochYearOffset(server));
        ResourceLocation activeCanon = CalendarCompat.canonicalize(profile.id());

        List<CalendarMarker> out = new ArrayList<>();
        for (CalendarEventDef def : defs) {
            if (def.profileFilter() != null) {
                ResourceLocation filterCanon = CalendarCompat.canonicalize(def.profileFilter());
                if (!def.profileFilter().equals(profile.id())
                        && (filterCanon == null || !filterCanon.equals(activeCanon))) {
                    continue;
                }
            }
            for (int d = 1; d <= daysInMonth; d++) {
                int dow = (int) Math.floorMod(firstDayWorld + (d - 1) + weekdayOffset, (long) dpw);
                if (def.rule().matches(server, profile, year, monthIndex, d, dow)) {
                    out.add(CalendarMarker.fromComponents(
                            def.id().toString(),
                            "abouttime:holidays",
                            def.category(),
                            def.title(),
                            def.description(),
                            def.icon(),
                            def.color(),
                            year, monthIndex, d,
                            def.notifyOnRollover()
                    ));
                }
            }
        }
        return out;
    }
}
