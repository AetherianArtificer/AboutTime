package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class CalendarDateFormatter {
    private CalendarDateFormatter() {}

    public enum Style {
        LONG("long", "abouttime.calendar.format.long", "%2$s %1$s, %3$s"),
        MEDIUM("medium", "abouttime.calendar.format.medium", "%2$s %1$s, %3$s"),
        SHORT("short", "abouttime.calendar.format.short", "%1$s/%6$s/%3$s"),
        WITH_WEEKDAY("with_weekday", "abouttime.calendar.format.with_weekday", "%4$s, %2$s %1$s, %3$s");

        public final String jsonKey;
        public final String key;
        public final String fallback;

        Style(String jsonKey, String key, String fallback) {
            this.jsonKey = jsonKey;
            this.key = key;
            this.fallback = fallback;
        }

        @Nullable
        public static Style byJsonKey(String s) {
            for (Style v : values()) if (v.jsonKey.equals(s)) return v;
            return null;
        }
    }

    public static Component format(MinecraftServer server, long worldDay, Style style) {
        CalendarDate date = AboutTimeCalendar.dateOf(server, worldDay);
        if (date == CalendarDate.UNKNOWN) return Component.empty();
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        if (profile == null) return Component.empty();
        Component month = monthName(profile, date.year(), date.monthIndex());
        Component weekday = weekdayLong(profile, date.dayOfWeek());

        int displayedYear = date.year();
        Component yearLabel;
        Era.Resolved resolved = profile.resolveEra(date.year());
        if (resolved != null) {
            displayedYear = resolved.displayedYear();
            yearLabel = resolved.era().name();
        } else {
            yearLabel = profile.yearSuffix() != null ? profile.yearSuffix() : Component.empty();
        }

        return buildFormat(profile.format(style), style,
                date.dayOfMonth(), month, displayedYear, weekday, yearLabel, date.monthIndex());
    }

    public static Component formatToday(MinecraftServer server, Style style) {
        return format(server, AboutTimeCalendar.worldDay(server), style);
    }

    public static Component formatClient(CalendarClientStore.Snapshot snap, Style style,
                                         int year, int monthIndex, int dayOfMonth, int dayOfWeek) {
        if (snap == null) return Component.empty();
        Component month = clientMonthName(snap, year, monthIndex);
        Component weekday = clientWeekdayLong(snap, dayOfWeek);

        int displayedYear = year;
        Component yearLabel;
        CalendarClientStore.EraResolved resolved = snap.resolveEra(year);
        if (resolved != null) {
            displayedYear = resolved.displayedYear();
            yearLabel = resolved.nameComponent();
        } else {
            yearLabel = snap.hasYearSuffix() ? snap.yearSuffixComponent() : Component.empty();
        }

        return buildFormat(null, style,
                dayOfMonth, month, displayedYear, weekday, yearLabel, monthIndex);
    }

    private static Component buildFormat(@Nullable Component override, Style style, Object... args) {
        if (override != null) {
            String[] kf = ComponentSync.extract(override);
            String key = kf[0];
            String fb = kf[1];
            if (!key.isEmpty()) {
                return Component.translatableWithFallback(key, fb.isEmpty() ? style.fallback : fb, args);
            }
            if (!fb.isEmpty()) {
                return Component.translatableWithFallback(style.key, fb, args);
            }
        }
        return Component.translatableWithFallback(style.key, style.fallback, args);
    }

    private static Component monthName(CalendarProfile profile, int year, int monthIndex) {
        List<MonthDef> ms = profile.monthsForYear(year);
        if (monthIndex >= 1 && monthIndex <= ms.size()) {
            return ms.get(monthIndex - 1).commonName();
        }
        return Component.translatableWithFallback("abouttime.calendar.month.fallback", "Month %s", monthIndex);
    }

    private static Component weekdayLong(CalendarProfile profile, int dayOfWeek) {
        if (profile.weekdays() == null) return Component.empty();
        if (dayOfWeek < 0 || dayOfWeek >= profile.weekdays().size()) return Component.empty();
        return profile.weekdays().get(dayOfWeek).longName();
    }

    private static Component clientMonthName(CalendarClientStore.Snapshot snap, int year, int monthIndex) {
        List<MonthDef> ms = snap.monthsForYear(year);
        if (monthIndex >= 1 && monthIndex <= ms.size()) {
            return ms.get(monthIndex - 1).commonName();
        }
        return Component.translatableWithFallback("abouttime.calendar.month.fallback", "Month %s", monthIndex);
    }

    private static Component clientWeekdayLong(CalendarClientStore.Snapshot snap, int dayOfWeek) {
        if (!snap.hasWeekdays()) return Component.empty();
        if (dayOfWeek < 0 || dayOfWeek >= snap.weekdays().size()) return Component.empty();
        return snap.weekdays().get(dayOfWeek).longComponent();
    }
}
