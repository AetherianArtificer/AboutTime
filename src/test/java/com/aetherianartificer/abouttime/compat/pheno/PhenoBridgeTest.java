package com.aetherianartificer.abouttime.compat.pheno;

import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.LeapRule;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.time.DayPhase;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.MoonPhase;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PhenoBridgeTest {

    @Test
    void moonPhaseTokenAndConditionMatching() {
        assertEquals(MoonPhase.FULL_MOON, PhenoBridge.parseMoonPhaseToken("full"));
        assertEquals(MoonPhase.FULL_MOON, PhenoBridge.parseMoonPhaseToken("full_moon"));
        assertEquals(MoonPhase.NEW_MOON, PhenoBridge.parseMoonPhaseToken("new"));
        assertEquals(MoonPhase.LAST_QUARTER, PhenoBridge.parseMoonPhaseToken("third_quarter"));
        assertEquals(MoonPhase.WAXING_GIBBOUS, PhenoBridge.parseMoonPhaseToken("waxing-gibbous"));

        JsonArray arr = new JsonArray();
        arr.add(new JsonPrimitive("full"));
        arr.add(new JsonPrimitive(4)); // NEW_MOON
        Set<MoonPhase> set = PhenoBridge.parseMoonPhaseSet(arr);
        assertEquals(Set.of(MoonPhase.FULL_MOON, MoonPhase.NEW_MOON), set);

        LunarEvent bloodMoon = new LunarEvent("blood_moon", Component.literal("Blood Moon"),
                Component.literal("Crimson moon"), 0xCC2222, true, 15);
        assertTrue(PhenoBridge.matchesMoonCondition(
                MoonPhase.FULL_MOON, Optional.of(bloodMoon), 15,
                Set.of(MoonPhase.FULL_MOON), Set.of("blood_moon"), true, 12));
        assertFalse(PhenoBridge.matchesMoonCondition(
                MoonPhase.NEW_MOON, Optional.of(bloodMoon), 15,
                Set.of(MoonPhase.FULL_MOON), Set.of(), null, null));
        assertFalse(PhenoBridge.matchesMoonCondition(
                MoonPhase.FULL_MOON, Optional.empty(), 15,
                Set.of(), Set.of(), true, null));
        assertFalse(PhenoBridge.matchesMoonCondition(
                MoonPhase.WANING_CRESCENT, Optional.empty(), 3,
                Set.of(), Set.of(), null, 11));
    }

    @Test
    void dayPhaseTokenAndConditionMatching() {
        assertEquals(DayPhase.DAWN, PhenoBridge.parseDayPhaseToken("dawn"));
        assertEquals(DayPhase.MIDNIGHT, PhenoBridge.parseDayPhaseToken("MIDNIGHT"));
        assertTrue(PhenoBridge.matchesDayPhaseCondition(DayPhase.NOON, Set.of(DayPhase.NOON, DayPhase.AFTERNOON), true));
        assertFalse(PhenoBridge.matchesDayPhaseCondition(DayPhase.MIDNIGHT, Set.of(), true));
        assertTrue(PhenoBridge.matchesDayPhaseCondition(DayPhase.DUSK, Set.of(), false));
    }

    @Test
    void monthAndLeapDayConditionMatching() {
        CalendarProfile gregorian = new CalendarProfile(
                DataPackLang.rl("abouttime", "test_greg"),
                Component.literal("Test Gregorian"),
                7,
                List.of(
                        new MonthDef(Component.literal("January"), 31),
                        new MonthDef(Component.literal("February"), 28),
                        new MonthDef(Component.literal("March"), 31)
                ),
                null, null, null, null,
                List.of(new LeapRule(
                        new LeapRule.Equals(4, 0),
                        new LeapRule.AdjustDays(2, 1)))
        );

        CalendarDate feb28Leap = new CalendarDate(2024, 2, 28, 0, 59, Season.WINTER);
        CalendarDate feb29Leap = new CalendarDate(2024, 2, 29, 1, 60, Season.WINTER);
        CalendarDate feb28Common = new CalendarDate(2025, 2, 28, 0, 59, Season.WINTER);

        assertTrue(PhenoBridge.isLeapYear(gregorian, 2024));
        assertFalse(PhenoBridge.isLeapYear(gregorian, 2025));
        assertFalse(PhenoBridge.isLeapDay(gregorian, feb28Leap));
        assertTrue(PhenoBridge.isLeapDay(gregorian, feb29Leap));
        assertFalse(PhenoBridge.isLeapDay(gregorian, feb28Common));

        assertTrue(PhenoBridge.matchesMonthCondition(gregorian, feb29Leap, Set.of(2), Set.of(), false, false));
        assertTrue(PhenoBridge.matchesMonthCondition(gregorian, feb29Leap, Set.of(), Set.of("february"), false, false));
        assertTrue(PhenoBridge.matchesMonthCondition(gregorian, new CalendarDate(2024, 3, 1, 0, 61, Season.SPRING),
                Set.of(), Set.of(), false, true));
        assertTrue(PhenoBridge.matchesMonthCondition(gregorian, new CalendarDate(2024, 1, 1, 0, 1, Season.WINTER),
                Set.of(), Set.of(), true, false));

        // Inserted leap month (e.g., lunisolar Adar II)
        CalendarProfile lunisolar = new CalendarProfile(
                DataPackLang.rl("abouttime", "test_lunisolar"),
                Component.literal("Test Lunisolar"),
                7,
                List.of(
                        new MonthDef(Component.literal("First"), 30),
                        new MonthDef(Component.literal("Second"), 30)
                ),
                null, null, null, null,
                List.of(new LeapRule(
                        new LeapRule.Equals(3, 0),
                        new LeapRule.InsertMonth(1, new MonthDef(Component.literal("Intercalary"), 30))))
        );

        assertTrue(PhenoBridge.isLeapYear(lunisolar, 3));
        assertFalse(PhenoBridge.isLeapYear(lunisolar, 4));
        assertTrue(PhenoBridge.isLeapDay(lunisolar, new CalendarDate(3, 2, 15, 0, 45, Season.SPRING)));
        assertFalse(PhenoBridge.isLeapDay(lunisolar, new CalendarDate(3, 1, 15, 0, 15, Season.SPRING)));
        assertFalse(PhenoBridge.isLeapDay(lunisolar, new CalendarDate(3, 3, 15, 0, 75, Season.SUMMER)));
    }
}
