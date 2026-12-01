package com.aetherianartificer.abouttime.api.v1.model;

import net.minecraft.network.chat.Component;

/** Immutable date snapshot: {@code month}, {@code dayOfMonth}, and {@code dayOfYear} are 1-based; {@code dayOfWeek} is 0-based. */
public record CalendarSnapshot(
        long worldDay,
        long lifeDay,
        int year,
        int month,
        int dayOfMonth,
        int dayOfWeek,
        int dayOfYear,
        String monthName,
        int monthDays,
        boolean intercalary,
        String weekdayName,
        String season,
        String profileId,
        Component formatted
) {
    public static final CalendarSnapshot UNKNOWN = new CalendarSnapshot(
            0L, 0L, 0, 1, 1, 0, 1, "", 0, false, "", "", "", Component.empty());
}
