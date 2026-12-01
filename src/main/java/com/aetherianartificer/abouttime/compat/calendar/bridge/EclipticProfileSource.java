package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.DynamicProfileSource;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class EclipticProfileSource implements DynamicProfileSource {

    private static final int TERMS_PER_YEAR = 24;
    private static final String NAME_KEY = "calendar_profile.abouttime.ecliptic.name";
    private static final String TERM_KEY_PREFIX = "info.eclipticseasons.environment.solar_term.";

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

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (!CalendarCompat.eclipticId().equals(canon)) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return Optional.empty();
        OptionalInt termLength = EclipticBridge.configTermLength();
        if (termLength.isEmpty()) return Optional.empty();
        int days = termLength.getAsInt();

        List<MonthDef> months = new ArrayList<>(TERMS_PER_YEAR);
        for (int i = 0; i < TERMS_PER_YEAR; i++) {
            months.add(new MonthDef(
                    Component.translatableWithFallback(TERM_KEY_PREFIX + TERM_NAMES[i], TERM_FALLBACKS[i]),
                    days));
        }
        return Optional.of(new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Ecliptic Seasons"), 7, months));
    }

    @Override
    public Set<ResourceLocation> knownIds() {
        return ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)
                ? Set.of(CalendarCompat.eclipticId())
                : Set.of();
    }
}
