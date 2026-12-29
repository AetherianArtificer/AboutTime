package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.DynamicProfileSource;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class EclipticProfileSource implements DynamicProfileSource {

    public static final int SPLIT_TERM_THRESHOLD = 9;
    private static final int TERMS_PER_SEASON = 6;
    private static final String NAME_KEY = "calendar_profile.abouttime.ecliptic.name";
    private static final String TERM_KEY_PREFIX = "info.eclipticseasons.environment.solar_term.";
    private static final String[] SEASON_KEYS = {
            "abouttime.season.spring", "abouttime.season.summer",
            "abouttime.season.autumn", "abouttime.season.winter"
    };
    private static final String[] SEASON_FALLBACKS = { "Spring", "Summer", "Autumn", "Winter" };
    private static final int[] SEASON_COLORS = { 0xFF6BBF59, 0xFFE8B93C, 0xFFD67332, 0xFF68AED6 };

    private static final String[] TERM_NAMES = {
            "beginning_of_spring", "rain_water", "insects_awakening", "spring_equinox", "fresh_green", "grain_rain",
            "beginning_of_summer", "lesser_fullness", "grain_in_ear", "summer_solstice", "lesser_heat", "greater_heat",
            "beginning_of_autumn", "end_of_heat", "white_dew", "autumnal_equinox", "cold_dew", "first_frost",
            "beginning_of_winter", "light_snow", "heavy_snow", "winter_solstice", "lesser_cold", "greater_cold"
    };

    private static final String[] TERM_FALLBACKS = {
            "Beginning of Spring", "Rain Water", "Insects Awakening", "Spring Equinox", "Fresh Green", "Grain Rain",
            "Beginning of Summer", "Lesser Fullness", "Grain in Ear", "Summer Solstice", "Lesser Heat", "Greater Heat",
            "Beginning of Autumn", "End of Heat", "White Dew", "Autumnal Equinox", "Cold Dew", "First Frost",
            "Beginning of Winter", "Light Snow", "Heavy Snow", "Winter Solstice", "Lesser Cold", "Greater Cold"
    };

    public static void registerMarkers() {
        CalendarMarkers.registerProvider("abouttime:ecliptic_terms", EclipticProfileSource::collectSolarTermMarkers);
    }

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id) {
        return tryBuild(id, false);
    }

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id, boolean townsteadLayout) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (!CalendarCompat.eclipticId().equals(canon)) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return Optional.empty();
        OptionalInt termLength = EclipticBridge.configTermLength();
        if (termLength.isEmpty()) return Optional.empty();
        int days = termLength.getAsInt();
        return Optional.of(townsteadLayout ? solarTermProfile(canon, days) : buildProfile(canon, days));
    }

    /**
     * Auto-granularity profile builder:
     * - termDays 1..2:  4 compact season pages, dpw = 6 (1 or 2 clean rows)
     * - termDays 3..8:  4 season pages, dpw = termDays (6 exact rows, one per Solar Term!)
     * - termDays >= 9: 24 Solar Term pages (Beginning of Spring .. Greater Cold), dpw = 7
     */
    public static CalendarProfile buildProfile(ResourceLocation canon, int rawTermDays) {
        int termDays = Math.max(1, rawTermDays);
        if (termDays >= SPLIT_TERM_THRESHOLD) {
            return solarTermProfile(canon, termDays);
        }

        int seasonDays = termDays * TERMS_PER_SEASON;
        int dpw = termDays <= 2 ? 6 : termDays;

        List<MonthDef> months = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            months.add(new MonthDef(
                    Component.translatableWithFallback(SEASON_KEYS[i], SEASON_FALLBACKS[i]),
                    seasonDays));
        }
        return new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Ecliptic Seasons"), dpw, months);
    }

    static CalendarProfile solarTermProfile(ResourceLocation canon, int termDays) {
        List<MonthDef> months = new ArrayList<>(24);
        for (int i = 0; i < 24; i++) {
            months.add(new MonthDef(
                    Component.translatableWithFallback(TERM_KEY_PREFIX + TERM_NAMES[i], TERM_FALLBACKS[i]),
                    Math.max(1, termDays)));
        }
        return new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Ecliptic Seasons"), 7, months);
    }

    private static List<CalendarMarker> collectSolarTermMarkers(MinecraftServer server, int year, int monthIndex) {
        if (server == null || monthIndex < 1 || monthIndex > 4) return List.of();
        CalendarProfile active = AboutTimeCalendar.activeProfile(server);
        if (active == null || active.months().size() != 4
                || !CalendarCompat.eclipticId().equals(CalendarCompat.canonicalize(active.id()))) {
            return List.of();
        }
        OptionalInt termLength = EclipticBridge.configTermLength();
        if (termLength.isEmpty()) return List.of();
        int termDays = Math.max(1, termLength.getAsInt());
        int seasonIdx = monthIndex - 1;
        int color = SEASON_COLORS[seasonIdx];

        List<CalendarMarker> out = new ArrayList<>(TERMS_PER_SEASON);
        for (int i = 0; i < TERMS_PER_SEASON; i++) {
            int termIdx = seasonIdx * TERMS_PER_SEASON + i;
            int day = 1 + i * termDays;
            out.add(CalendarMarker.fromComponents(
                    "ecliptic:" + TERM_NAMES[termIdx],
                    "abouttime:ecliptic_terms",
                    "solar_term",
                    Component.translatableWithFallback(TERM_KEY_PREFIX + TERM_NAMES[termIdx], TERM_FALLBACKS[termIdx]),
                    Component.empty(),
                    "minecraft:clock",
                    color,
                    year, monthIndex, day,
                    false
            ));
        }
        return out;
    }

    @Override
    public Set<ResourceLocation> knownIds() {
        return ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)
                ? Set.of(CalendarCompat.eclipticId())
                : Set.of();
    }
}
