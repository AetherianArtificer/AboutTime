package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.client.gui.calendar.CalendarDayRegistry;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.compat.calendar.bridge.EclipticProfileSource;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneProfileSource;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SeasonalGranularityAndDayUiTest {

    @Test
    void sereneAutoGranularityHandlesTinyNormalAndHugeSubSeasonDays() {
        // Tiny (1..3): 4 compact season pages, 3 exact rows
        CalendarProfile tiny1 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 1);
        assertEquals(4, tiny1.months().size());
        assertEquals(3, tiny1.months().get(0).days());
        assertEquals(1, tiny1.daysPerWeek());

        CalendarProfile tiny3 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 3);
        assertEquals(4, tiny3.months().size());
        assertEquals(9, tiny3.months().get(0).days());
        assertEquals(3, tiny3.daysPerWeek());

        // Default (8): 4 season pages, 3x8 = 24 days
        CalendarProfile def8 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 8);
        assertEquals(4, def8.months().size());
        assertEquals(24, def8.months().get(0).days());
        assertEquals(8, def8.daysPerWeek());

        // Medium even (12): 4 season pages, 6x6 = 36 days (2 rows per sub-season)
        CalendarProfile med12 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 12);
        assertEquals(4, med12.months().size());
        assertEquals(36, med12.months().get(0).days());
        assertEquals(6, med12.daysPerWeek());

        // Huge (15, 60): auto-splits into 12 sub-season pages, dpw = 7
        CalendarProfile split15 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 15);
        assertEquals(12, split15.months().size());
        assertEquals(15, split15.months().get(0).days());
        assertEquals(7, split15.daysPerWeek());

        CalendarProfile huge60 = SereneProfileSource.buildProfile(CalendarCompat.sereneId(), 60);
        assertEquals(12, huge60.months().size());
        assertEquals(60, huge60.months().get(0).days());
        assertEquals(7, huge60.daysPerWeek());
    }

    @Test
    void eclipticAutoGranularityHandlesTinyNormalAndHugeTermLengths() {
        // Tiny (1..2): 4 compact season pages, dpw = 6
        CalendarProfile tiny1 = EclipticProfileSource.buildProfile(CalendarCompat.eclipticId(), 1);
        assertEquals(4, tiny1.months().size());
        assertEquals(6, tiny1.months().get(0).days());
        assertEquals(6, tiny1.daysPerWeek());

        // Default (7): 4 season pages, 6x7 = 42 days (1 row per Solar Term)
        CalendarProfile def7 = EclipticProfileSource.buildProfile(CalendarCompat.eclipticId(), 7);
        assertEquals(4, def7.months().size());
        assertEquals(42, def7.months().get(0).days());
        assertEquals(7, def7.daysPerWeek());

        // Huge (9, 45): auto-splits into 24 Solar Term pages, dpw = 7
        CalendarProfile split9 = EclipticProfileSource.buildProfile(CalendarCompat.eclipticId(), 9);
        assertEquals(24, split9.months().size());
        assertEquals(9, split9.months().get(0).days());
        assertEquals(7, split9.daysPerWeek());

        CalendarProfile huge45 = EclipticProfileSource.buildProfile(CalendarCompat.eclipticId(), 45);
        assertEquals(24, huge45.months().size());
        assertEquals(45, huge45.months().get(0).days());
        assertEquals(7, huge45.daysPerWeek());
    }

    @Test
    void calendarDayRegistrySortsByCategoryPriorityAndFindsLunar() {
        CalendarMarker custom = CalendarMarker.fromComponents("c1", "test", "custom", Component.literal("Market Day"), Component.empty(), "", 0xFFB89660, 1, 1, 1, false);
        CalendarMarker season = CalendarMarker.fromComponents("s1", "test", "season", Component.literal("Mid Spring"), Component.empty(), "", 0xFF6BBF59, 1, 1, 1, false);
        CalendarMarker birthday = CalendarMarker.fromComponents("b1", "test", "birthday", Component.literal("Ada's Birthday"), Component.empty(), "", 0xFFE882A4, 1, 1, 1, false);
        CalendarMarker lunar = CalendarMarker.fromComponents("l1", "test", "lunar", Component.literal("Blood Moon"), Component.empty(), "", 0xFFC93030, 1, 1, 1, false);
        CalendarMarker holiday = CalendarMarker.fromComponents("h1", "test", "festival", Component.literal("Harvest Festival"), Component.empty(), "", 0xFFE6A832, 1, 1, 1, false);

        List<CalendarMarker> sorted = CalendarDayRegistry.sortByPriority(List.of(custom, season, birthday, lunar, holiday));
        assertEquals(List.of("h1", "l1", "b1", "s1", "c1"),
                sorted.stream().map(CalendarMarker::id).toList());

        CalendarMarker foundLunar = CalendarDayRegistry.findLunarMarker(sorted);
        assertNotNull(foundLunar);
        assertEquals("l1", foundLunar.id());
        assertEquals("festival", CalendarDayRegistry.normalizeCategory("holiday"));
    }
}
