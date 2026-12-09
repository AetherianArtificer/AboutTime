package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.calendar.types.VanillaMath;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GregorianWeekdayAlignmentTest {

    private static CalendarProfile gregorianProfile() {
        return new CalendarProfile(
                DataPackLang.rl("abouttime", "default"),
                Component.literal("Gregorian"),
                7,
                List.of(
                        new MonthDef(Component.literal("January"), 31),
                        new MonthDef(Component.literal("February"), 28),
                        new MonthDef(Component.literal("March"), 31),
                        new MonthDef(Component.literal("April"), 30),
                        new MonthDef(Component.literal("May"), 31),
                        new MonthDef(Component.literal("June"), 30),
                        new MonthDef(Component.literal("July"), 31),
                        new MonthDef(Component.literal("August"), 31),
                        new MonthDef(Component.literal("September"), 30),
                        new MonthDef(Component.literal("October"), 31),
                        new MonthDef(Component.literal("November"), 30),
                        new MonthDef(Component.literal("December"), 31)
                ),
                null, null, null, null,
                List.of(
                        new LeapRule(new LeapRule.Equals(4, 0), new LeapRule.AdjustDays(2, 1)),
                        new LeapRule(new LeapRule.Equals(100, 0), new LeapRule.AdjustDays(2, -1)),
                        new LeapRule(new LeapRule.Equals(400, 0), new LeapRule.AdjustDays(2, 1))
                )
        );
    }

    @Test
    void gregorianDatesMatchRealWorldWeekdaysAcrossYears() {
        CalendarProfile greg = gregorianProfile();
        assertTrue(LeapEngine.isGregorianLayout(greg));
        VanillaMath math = new VanillaMath();

        // Anchor epochYearOffset = 2026 (just like Match Real Today in 2026)
        int epoch = 2026;
        assertEquals(DayOfWeek.THURSDAY.getValue() - 1, LeapEngine.weekdayOffset(greg, epoch));

        // Verify a wide range of real-world dates: past leap day, 2026 dates, and future year
        List<LocalDate> samples = List.of(
                LocalDate.of(2000, 1, 1),   // Saturday
                LocalDate.of(2024, 2, 29),  // Thursday (leap day)
                LocalDate.of(2026, 1, 1),   // Thursday
                LocalDate.of(2026, 11, 1),  // Sunday
                LocalDate.of(2026, 11, 30), // Monday
                LocalDate.of(2026, 12, 1),  // Tuesday
                LocalDate.of(2026, 12, 25), // Friday
                LocalDate.of(2027, 1, 1),   // Friday
                LocalDate.of(2028, 2, 29)   // Tuesday (leap day)
        );

        for (LocalDate target : samples) {
            long worldDay = LeapEngine.worldDayAtYearStart(greg.months(), greg.leapRules(), target.getYear(), epoch)
                    + LeapEngine.daysBeforeMonth(greg.months(), greg.leapRules(), target.getYear(), target.getMonthValue())
                    + (target.getDayOfMonth() - 1);
            CalendarDate computed = math.compute(null, greg, worldDay, epoch);
            assertEquals(target.getYear(), computed.year(), "year for " + target);
            assertEquals(target.getMonthValue(), computed.monthIndex(), "month for " + target);
            assertEquals(target.getDayOfMonth(), computed.dayOfMonth(), "day for " + target);
            assertEquals(target.getDayOfWeek().getValue() - 1, computed.dayOfWeek(),
                    "weekday mismatch for " + target + " (expected " + target.getDayOfWeek() + ")");
        }
    }

    @Test
    void nonGregorianProfilesKeepZeroWeekdayOffset() {
        CalendarProfile twelveMoons = CalendarProfileBuilder.uniform(
                DataPackLang.rl("abouttime", "twelve_moons"),
                "calendar_profile.abouttime.twelve_moons.name", "Twelve Moons",
                7,
                new String[]{"M1", "M2", "M3", "M4", "M5", "M6", "M7", "M8", "M9", "M10", "M11", "M12"},
                30, null);
        assertFalse(LeapEngine.isGregorianLayout(twelveMoons));
        assertEquals(0, LeapEngine.weekdayOffset(twelveMoons, 2026));
    }
}
