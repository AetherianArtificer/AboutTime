package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Worlds imported from Townstead keep its month layouts at the season mods' default settings. */
class TownsteadLayoutTest {

    @Test
    void sereneKeepsTwelveMonthsOfEightDays() {
        CalendarProfile profile = SereneProfileSource.subSeasonProfile(CalendarCompat.sereneId(), 8, 6);
        assertEquals(12, profile.months().size());
        assertEquals(8, profile.months().get(0).days());
        assertEquals(6, profile.daysPerWeek());
    }

    @Test
    void eclipticKeepsTwentyFourSolarTerms() {
        CalendarProfile profile = EclipticProfileSource.solarTermProfile(CalendarCompat.eclipticId(), 7);
        assertEquals(24, profile.months().size());
        assertEquals(7, profile.months().get(0).days());
        assertEquals(7, profile.daysPerWeek());
    }
}
