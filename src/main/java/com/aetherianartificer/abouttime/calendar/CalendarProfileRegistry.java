package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class CalendarProfileRegistry {
    private static volatile Map<ResourceLocation, CalendarProfile> PROFILES = Map.of();

    private CalendarProfileRegistry() {}

    static void replaceAll(Map<ResourceLocation, CalendarProfile> next) {
        Map<ResourceLocation, CalendarProfile> copy = new LinkedHashMap<>(next);
        PROFILES = Map.copyOf(copy);
    }

    @Nullable
    public static CalendarProfile byId(@Nullable ResourceLocation id) {
        if (id == null) return null;
        CalendarProfile direct = PROFILES.get(id);
        if (direct != null) return direct;
        ResourceLocation canonical = CalendarCompat.canonicalize(id);
        return canonical != null && !canonical.equals(id) ? PROFILES.get(canonical) : null;
    }

    public static List<CalendarProfile> all() {
        return List.copyOf(PROFILES.values());
    }

    public static List<String> idStrings() {
        return PROFILES.keySet().stream()
                .map(ResourceLocation::toString)
                .collect(Collectors.toUnmodifiableList());
    }

    public static boolean isEmpty() {
        return PROFILES.isEmpty();
    }
}
