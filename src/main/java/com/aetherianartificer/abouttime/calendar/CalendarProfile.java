package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record CalendarProfile(
        ResourceLocation id,
        Component displayName,
        int daysPerWeek,
        List<MonthDef> months,
        @Nullable Component yearSuffix,
        @Nullable List<WeekdayDef> weekdays,
        @Nullable List<Era> eras,
        @Nullable Map<CalendarDateFormatter.Style, Component> formats,
        @Nullable List<LeapRule> leapRules
) {
    public CalendarProfile {
        if (daysPerWeek <= 0) throw new IllegalArgumentException("daysPerWeek must be > 0");
        if (months == null) throw new IllegalArgumentException("months must not be null");
        months = List.copyOf(months);
        if (weekdays != null) {
            if (weekdays.size() != daysPerWeek) {
                throw new IllegalArgumentException("weekdays length (" + weekdays.size()
                        + ") must equal daysPerWeek (" + daysPerWeek + ")");
            }
            weekdays = List.copyOf(weekdays);
        }
        if (eras != null) {
            java.util.List<Era> sorted = new java.util.ArrayList<>(eras);
            sorted.sort(java.util.Comparator.comparingInt(Era::startYear));
            eras = List.copyOf(sorted);
        }
        if (formats != null && formats.isEmpty()) {
            formats = null;
        } else if (formats != null) {
            EnumMap<CalendarDateFormatter.Style, Component> copy =
                    new EnumMap<>(CalendarDateFormatter.Style.class);
            copy.putAll(formats);
            formats = java.util.Collections.unmodifiableMap(copy);
        }
        if (leapRules != null && leapRules.isEmpty()) {
            leapRules = null;
        } else if (leapRules != null) {
            leapRules = List.copyOf(leapRules);
        }
    }

    public CalendarProfile(
            ResourceLocation id,
            Component displayName,
            int daysPerWeek,
            List<MonthDef> months
    ) {
        this(id, displayName, daysPerWeek, months, null, null, null, null, null);
    }

    public CalendarProfile(
            ResourceLocation id,
            Component displayName,
            int daysPerWeek,
            List<MonthDef> months,
            @Nullable Component yearSuffix
    ) {
        this(id, displayName, daysPerWeek, months, yearSuffix, null, null, null, null);
    }

    public CalendarProfile(
            ResourceLocation id,
            Component displayName,
            int daysPerWeek,
            List<MonthDef> months,
            @Nullable Component yearSuffix,
            @Nullable List<WeekdayDef> weekdays
    ) {
        this(id, displayName, daysPerWeek, months, yearSuffix, weekdays, null, null, null);
    }

    public CalendarProfile(
            ResourceLocation id,
            Component displayName,
            int daysPerWeek,
            List<MonthDef> months,
            @Nullable Component yearSuffix,
            @Nullable List<WeekdayDef> weekdays,
            @Nullable List<Era> eras
    ) {
        this(id, displayName, daysPerWeek, months, yearSuffix, weekdays, eras, null, null);
    }

    public CalendarProfile(
            ResourceLocation id,
            Component displayName,
            int daysPerWeek,
            List<MonthDef> months,
            @Nullable Component yearSuffix,
            @Nullable List<WeekdayDef> weekdays,
            @Nullable List<Era> eras,
            @Nullable Map<CalendarDateFormatter.Style, Component> formats
    ) {
        this(id, displayName, daysPerWeek, months, yearSuffix, weekdays, eras, formats, null);
    }

    @Nullable
    public Component format(CalendarDateFormatter.Style style) {
        return formats == null ? null : formats.get(style);
    }

    @Nullable
    public Era.Resolved resolveEra(int year) {
        if (eras == null || eras.isEmpty()) return null;
        int chosenIdx = 0;
        for (int i = 0; i < eras.size(); i++) {
            if (eras.get(i).startYear() <= year) chosenIdx = i;
            else break;
        }
        Era chosen = eras.get(chosenIdx);
        Era next = (chosenIdx + 1 < eras.size()) ? eras.get(chosenIdx + 1) : null;

        int displayed;
        if (chosen.direction() == Era.Direction.DESCENDING && next != null) {
            displayed = next.startYear() - year - 1 + chosen.firstYearDisplayedAs();
        } else {
            displayed = year - chosen.startYear() + chosen.firstYearDisplayedAs();
        }
        return new Era.Resolved(chosen, displayed);
    }

    public int daysPerYear() {
        int total = 0;
        for (MonthDef m : months) total += m.days();
        return total;
    }

    public int daysInYear(int year) {
        return LeapEngine.daysInYear(months, leapRules, year);
    }

    public int daysInMonth(int year, int monthIndex) {
        return LeapEngine.daysInMonth(months, leapRules, year, monthIndex);
    }

    public List<MonthDef> monthsForYear(int year) {
        return LeapEngine.layoutForYear(months, leapRules, year).months();
    }
}
