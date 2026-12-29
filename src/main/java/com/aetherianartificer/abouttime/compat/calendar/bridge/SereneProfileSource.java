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

public final class SereneProfileSource implements DynamicProfileSource {

    public static final int SPLIT_SUBSEASON_THRESHOLD = 15;
    private static final String NAME_KEY = "calendar_profile.abouttime.serene.name";
    private static final String SUB_KEY_PREFIX = "calendar_profile.abouttime.serene.month.";
    private static final String[] SEASON_KEYS = {
            "abouttime.season.spring", "abouttime.season.summer",
            "abouttime.season.autumn", "abouttime.season.winter"
    };
    private static final String[] SEASON_FALLBACKS = { "Spring", "Summer", "Autumn", "Winter" };
    private static final int[] SEASON_COLORS = { 0xFF6BBF59, 0xFFE8B93C, 0xFFD67332, 0xFF68AED6 };
    private static final String[] SUB_SHORT_NAMES = {
            "early_spring", "mid_spring", "late_spring",
            "early_summer", "mid_summer", "late_summer",
            "early_autumn", "mid_autumn", "late_autumn",
            "early_winter", "mid_winter", "late_winter"
    };
    private static final String[] SUB_FALLBACKS = {
            "Early Spring", "Mid Spring", "Late Spring",
            "Early Summer", "Mid Summer", "Late Summer",
            "Early Autumn", "Mid Autumn", "Late Autumn",
            "Early Winter", "Mid Winter", "Late Winter"
    };

    public static void registerMarkers() {
        CalendarMarkers.registerProvider("abouttime:serene_subseasons", SereneProfileSource::collectSubSeasonMarkers);
    }

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id) {
        return tryBuild(id, false);
    }

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id, boolean townsteadLayout) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (!CalendarCompat.sereneId().equals(canon)) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID)) return Optional.empty();
        OptionalInt subSeasonDays = SereneBridge.configSubSeasonDays();
        if (subSeasonDays.isEmpty()) return Optional.empty();
        int days = subSeasonDays.getAsInt();
        return Optional.of(townsteadLayout ? subSeasonProfile(canon, days, 6) : buildProfile(canon, days));
    }

    /**
     * Auto-granularity profile builder:
     * - subDays 1..8:   4 season pages, dpw = subDays (3 exact rows: Early / Mid / Late)
     * - subDays 9..14:  4 season pages, dpw = subDays/2 when even (6 aligned rows) else 7
     * - subDays >= 15: 12 sub-season pages (Early Spring .. Late Winter), dpw = 7
     */
    public static CalendarProfile buildProfile(ResourceLocation canon, int rawSubDays) {
        int subDays = Math.max(1, rawSubDays);
        if (subDays >= SPLIT_SUBSEASON_THRESHOLD) {
            return subSeasonProfile(canon, subDays, 7);
        }

        int seasonDays = subDays * 3;
        int dpw;
        if (subDays <= 8) {
            dpw = subDays;
        } else if (subDays % 2 == 0) {
            dpw = subDays / 2;
        } else {
            dpw = 7;
        }

        List<MonthDef> months = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            months.add(new MonthDef(
                    Component.translatableWithFallback(SEASON_KEYS[i], SEASON_FALLBACKS[i]),
                    seasonDays));
        }
        return new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Serene Seasons"), dpw, months);
    }

    static CalendarProfile subSeasonProfile(ResourceLocation canon, int subDays, int daysPerWeek) {
        List<MonthDef> months = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            months.add(new MonthDef(
                    Component.translatableWithFallback(SUB_KEY_PREFIX + SUB_SHORT_NAMES[i], SUB_FALLBACKS[i]),
                    Math.max(1, subDays)));
        }
        return new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "Serene Seasons"), daysPerWeek, months);
    }

    private static List<CalendarMarker> collectSubSeasonMarkers(MinecraftServer server, int year, int monthIndex) {
        if (server == null || monthIndex < 1 || monthIndex > 4) return List.of();
        CalendarProfile active = AboutTimeCalendar.activeProfile(server);
        if (active == null || active.months().size() != 4
                || !CalendarCompat.sereneId().equals(CalendarCompat.canonicalize(active.id()))) {
            return List.of();
        }
        OptionalInt subSeasonDays = SereneBridge.configSubSeasonDays();
        if (subSeasonDays.isEmpty()) return List.of();
        int subDays = Math.max(1, subSeasonDays.getAsInt());
        int seasonIdx = monthIndex - 1;
        int color = SEASON_COLORS[seasonIdx];

        List<CalendarMarker> out = new ArrayList<>(3);
        for (int part = 0; part < 3; part++) {
            int subIdx = seasonIdx * 3 + part;
            int day = 1 + part * subDays;
            out.add(CalendarMarker.fromComponents(
                    "serene:" + SUB_SHORT_NAMES[subIdx],
                    "abouttime:serene_subseasons",
                    "season",
                    Component.translatableWithFallback(SUB_KEY_PREFIX + SUB_SHORT_NAMES[subIdx], SUB_FALLBACKS[subIdx]),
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
        return ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID) && !CalendarCompat.isSereneApiStub()
                ? Set.of(CalendarCompat.sereneId())
                : Set.of();
    }
}
