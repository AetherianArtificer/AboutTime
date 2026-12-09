package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AboutTimePerfBenchmarkTest {

    private static CalendarProfile loadProfile(String name) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        Path file = null;
        while (dir != null) {
            Path candidate = dir.resolve("src/main/resources/data/abouttime/calendar_profile/" + name + ".json");
            if (Files.exists(candidate)) {
                file = candidate;
                break;
            }
            dir = dir.getParent();
        }
        if (file == null) throw new IllegalStateException("Could not locate calendar_profile/" + name + ".json");
        JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        return CalendarProfileJsonLoader.parseProfile(DataPackLang.rl("abouttime", name), obj, Map.of());
    }

    @Test
    void leapEngineFastPathMatchesExactRoundTripsAcrossCyclicAndNegativeDates() throws Exception {
        for (String name : List.of("default", "julian", "hebrew", "islamic_hijri", "persian_solar_hijri", "four_seasons")) {
            CalendarProfile p = loadProfile(name);
            int[] epochs = {0, 1000, 2026};
            long[] testDays = {-200_000L, -1461L, -366L, -1L, 0L, 1L, 59L, 365L, 366L, 1460L, 1461L, 146_097L, 365_242L};
            for (int epoch : epochs) {
                for (long wd : testDays) {
                    LeapEngine.Split s = LeapEngine.splitWorldDay(p.months(), p.leapRules(), wd, epoch);
                    long reconstructed = LeapEngine.worldDayAtYearStart(p.months(), p.leapRules(), s.year(), epoch)
                            + LeapEngine.daysBeforeMonth(p.months(), p.leapRules(), s.year(), s.monthIndex())
                            + (s.dayOfMonth() - 1);
                    assertEquals(wd, reconstructed,
                            "Round-trip mismatch for " + name + " epoch=" + epoch + " wd=" + wd + " split=" + s);
                }
            }
        }
    }

    @Test
    void markersClientStoreReturnsPreSortedZeroAllocSlices() {
        List<CalendarMarker> markers = new ArrayList<>();
        markers.add(CalendarMarker.fromComponents("c", "src", "custom", Component.literal("Custom"), Component.empty(), "", 0, 2026, 12, 8, false));
        markers.add(CalendarMarker.fromComponents("l", "src", "lunar", Component.literal("Blood Moon"), Component.empty(), "", 0, 2026, 12, 8, false));
        markers.add(CalendarMarker.fromComponents("h", "src", "holiday", Component.literal("Festival"), Component.empty(), "", 0, 2026, 12, 8, false));
        CalendarMarkersClientStore.set(markers);

        List<CalendarMarker> day = CalendarMarkersClientStore.forDay(2026, 12, 8);
        assertEquals(3, day.size());
        assertEquals("h", day.get(0).id());
        assertEquals("l", day.get(1).id());
        assertEquals("c", day.get(2).id());
        assertTrue(CalendarMarkersClientStore.forDay(2026, 12, 9).isEmpty());
        CalendarMarkersClientStore.clear();
    }
}
