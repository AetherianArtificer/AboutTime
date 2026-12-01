package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.events.CalendarEventDef;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalendarCoreTest {

    @Test
    void cyclePhaseWrapsCleanly() {
        assertEquals(0.0, SeasonClock.cyclePhase(0, 0.0, 96), 1e-9);
        assertEquals(0.5, SeasonClock.cyclePhase(48, 0.0, 96), 1e-9);
        assertEquals(0.25, SeasonClock.cyclePhase(120, 0.0, 96), 1e-9);
    }

    @Test
    void gregorianLeapRulesCompute29DayFebOnLeapYears() {
        List<MonthDef> months = List.of(
                new MonthDef(Component.literal("Jan"), 31),
                new MonthDef(Component.literal("Feb"), 28),
                new MonthDef(Component.literal("Mar"), 31)
        );
        List<LeapRule> rules = List.of(
                new LeapRule(new LeapRule.Equals(4, 0), new LeapRule.AdjustDays(2, 1)),
                new LeapRule(new LeapRule.Equals(100, 0), new LeapRule.AdjustDays(2, -1)),
                new LeapRule(new LeapRule.Equals(400, 0), new LeapRule.AdjustDays(2, 1))
        );
        assertEquals(29, LeapEngine.daysInMonth(months, rules, 2024, 2));
        assertEquals(28, LeapEngine.daysInMonth(months, rules, 1900, 2));
        assertEquals(29, LeapEngine.daysInMonth(months, rules, 2000, 2));
        assertEquals(28, LeapEngine.daysInMonth(months, rules, 2025, 2));
    }

    @Test
    void nthWeekdayAndIntercalaryRulesMatchAccurately() {
        CalendarProfile profile = new CalendarProfile(
                ResourceLocation.tryParse("abouttime:test"),
                Component.literal("Test"),
                7,
                List.of(
                        new MonthDef(Component.literal("M1"), 30),
                        new MonthDef(Component.literal("Festival"), 1)
                )
        );
        var secondMonday = new CalendarEventDef.NthWeekday(1, 0, 2);
        assertTrue(secondMonday.matches(null, profile, 1000, 1, 8, 0));
        assertFalse(secondMonday.matches(null, profile, 1000, 1, 1, 0));

        var lastSunday = new CalendarEventDef.NthWeekday(1, 6, -1);
        assertTrue(lastSunday.matches(null, profile, 1000, 1, 28, 6));
        assertFalse(lastSunday.matches(null, profile, 1000, 1, 21, 6));

        var intercalary = new CalendarEventDef.Intercalary(null);
        assertTrue(intercalary.matches(null, profile, 1000, 2, 1, 3));
        assertFalse(intercalary.matches(null, profile, 1000, 1, 1, 3));
    }

    @Test
    void dayPhaseAndClockFormatting() {
        assertEquals(DayPhase.DAWN, DayPhase.fromTimeOfDay(0));
        assertEquals("06:00", DayPhase.formatClock(0, true));
        assertEquals("6:00 AM", DayPhase.formatClock(0, false));
        assertEquals(DayPhase.NOON, DayPhase.fromTimeOfDay(6000));
        assertEquals("12:00", DayPhase.formatClock(6000, true));
        assertEquals("12:00 PM", DayPhase.formatClock(6000, false));
        assertEquals(DayPhase.MIDNIGHT, DayPhase.fromTimeOfDay(18000));
        assertEquals("00:00", DayPhase.formatClock(18000, true));
        assertEquals("12:00 AM", DayPhase.formatClock(18000, false));
    }

    @Test
    void leapDayDetectionMatchesGregorianAndIntercalary() {
        List<MonthDef> months = List.of(
                new MonthDef(Component.literal("Jan"), 31),
                new MonthDef(Component.literal("Feb"), 28),
                new MonthDef(Component.literal("Mar"), 31)
        );
        List<LeapRule> rules = List.of(
                new LeapRule(new LeapRule.Equals(4, 0), new LeapRule.AdjustDays(2, 1)),
                new LeapRule(new LeapRule.Equals(100, 0), new LeapRule.AdjustDays(2, -1)),
                new LeapRule(new LeapRule.Equals(400, 0), new LeapRule.AdjustDays(2, 1))
        );
        CalendarProfile gregorian = new CalendarProfile(
                ResourceLocation.tryParse("abouttime:greg_test"),
                Component.literal("Gregorian"),
                7, months, null, null, null, null, rules
        );
        assertTrue(AboutTimeAdvancements.isLeapDay(gregorian, 2024, 2, 29));
        assertFalse(AboutTimeAdvancements.isLeapDay(gregorian, 2024, 2, 28));
        assertFalse(AboutTimeAdvancements.isLeapDay(gregorian, 1900, 2, 29));
        assertFalse(AboutTimeAdvancements.isLeapDay(gregorian, 2025, 2, 28));
    }
}
