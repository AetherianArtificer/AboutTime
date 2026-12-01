package com.aetherianartificer.abouttime.api.v1.model;

import java.util.List;

public record CalendarProfileSnapshot(
        String id,
        String displayName,
        int daysPerWeek,
        int daysPerYear,
        boolean hasLeapRules,
        boolean stretched,
        List<MonthInfo> months,
        List<WeekdayInfo> weekdays
) {
    public record MonthInfo(int index, String name, int days, boolean intercalary) {}
    public record WeekdayInfo(int index, String longName, String shortName) {}

    public static final CalendarProfileSnapshot EMPTY = new CalendarProfileSnapshot(
            "", "", 7, 0, false, false, List.of(), List.of());
}
