package com.aetherianartificer.abouttime.api.v1.model;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/**
 * The whole active calendar, with names that still translate for each player.
 * {@code months} is the ordinary year; apply {@code leapRules}, or ask
 * {@code CalendarApi.monthsForYear}, for the months of one year.
 */
public record CalendarProfileDetails(
        String id,
        Component displayName,
        int daysPerWeek,
        boolean stretched,
        List<Month> months,
        List<Weekday> weekdays,
        Component yearSuffix,
        List<Era> eras,
        Map<String, Component> formats,
        List<LeapRule> leapRules
) {
    public record Month(Component name, int days) {}

    public record Weekday(Component longName, Component shortName) {}

    /** {@code descending} eras count down, like years BC. */
    public record Era(Component name, int startYear, int firstYearDisplayedAs, boolean descending) {}

    /** Applies {@code change} to every year that {@code when} matches. */
    public record LeapRule(YearMatch when, MonthChange change) {}

    public enum MatchType { REMAINDER, ALL, ANY }

    /**
     * REMAINDER matches when {@code year mod modulus} is one of {@code remainders}.
     * ALL and ANY combine {@code parts}.
     */
    public record YearMatch(MatchType type, int modulus, List<Integer> remainders, List<YearMatch> parts) {}

    public enum ChangeType { ADJUST_DAYS, INSERT_MONTH, RENAME_MONTH }

    /**
     * ADJUST_DAYS adds {@code days} to the 1-based {@code month}. INSERT_MONTH adds a month of {@code days}
     * after {@code month}, where 0 is the start of the year and -1 the end. RENAME_MONTH only uses {@code name}.
     */
    public record MonthChange(ChangeType type, int month, int days, Component name) {}

    public static final CalendarProfileDetails EMPTY = new CalendarProfileDetails(
            "", Component.empty(), 7, false, List.of(), List.of(), Component.empty(), List.of(), Map.of(), List.of());
}
