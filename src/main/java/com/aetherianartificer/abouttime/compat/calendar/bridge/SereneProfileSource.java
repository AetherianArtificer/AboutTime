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

public final class SereneProfileSource implements DynamicProfileSource {

    private static final String NAME_KEY = "calendar_profile.abouttime.serene.name";
    private static final String MONTH_KEY_PREFIX = "calendar_profile.abouttime.serene.month.";
    private static final String[] MONTH_SHORT_NAMES = {
            "early_spring", "mid_spring", "late_spring",
            "early_summer", "mid_summer", "late_summer",
            "early_autumn", "mid_autumn", "late_autumn",
            "early_winter", "mid_winter", "late_winter"
    };
    private static final String[] MONTH_FALLBACKS = {
            "Early Spring", "Mid Spring", "Late Spring",
            "Early Summer", "Mid Summer", "Late Summer",
            "Early Autumn", "Mid Autumn", "Late Autumn",
            "Early Winter", "Mid Winter", "Late Winter"
    };

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (!CalendarCompat.sereneId().equals(canon)) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID)) return Optional.empty();
        OptionalInt subSeasonDays = SereneBridge.configSubSeasonDays();
        if (subSeasonDays.isEmpty()) return Optional.empty();
        int days = subSeasonDays.getAsInt();

        List<MonthDef> months = new ArrayList<>(MONTH_SHORT_NAMES.length);
        for (int i = 0; i < MONTH_SHORT_NAMES.length; i++) {
            months.add(new MonthDef(Component.translatableWithFallback(
                    MONTH_KEY_PREFIX + MONTH_SHORT_NAMES[i], MONTH_FALLBACKS[i]), days));
        }
        return Optional.of(new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Serene Seasons"), 6, months));
    }

    @Override
    public Set<ResourceLocation> knownIds() {
        return ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID) && !CalendarCompat.isSereneApiStub()
                ? Set.of(CalendarCompat.sereneId())
                : Set.of();
    }
}
