package com.aetherianartificer.abouttime.calendar;

import org.jetbrains.annotations.Nullable;

public record CalendarDate(
        int year,
        int monthIndex,
        int dayOfMonth,
        int dayOfWeek,
        int dayOfYear,
        @Nullable Season season
) {
    public static final CalendarDate UNKNOWN = new CalendarDate(0, 1, 1, 0, 1, null);
}
