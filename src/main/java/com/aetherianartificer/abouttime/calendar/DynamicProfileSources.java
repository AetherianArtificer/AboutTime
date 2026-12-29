package com.aetherianartificer.abouttime.calendar;

import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

public final class DynamicProfileSources {

    private static final CopyOnWriteArrayList<DynamicProfileSource> SOURCES = new CopyOnWriteArrayList<>();

    private DynamicProfileSources() {}

    public static void register(DynamicProfileSource source) {
        if (source != null) SOURCES.addIfAbsent(source);
    }

    public static Optional<CalendarProfile> tryBuild(ResourceLocation id, boolean townsteadLayout) {
        if (id == null) return Optional.empty();
        for (DynamicProfileSource source : SOURCES) {
            try {
                Optional<CalendarProfile> result = source.tryBuild(id, townsteadLayout);
                if (result != null && result.isPresent()) return result;
            } catch (Throwable ignored) {
            }
        }
        return Optional.empty();
    }

    public static Set<ResourceLocation> listKnownIds() {
        Set<ResourceLocation> out = new LinkedHashSet<>();
        for (DynamicProfileSource source : SOURCES) {
            try {
                Set<ResourceLocation> ids = source.knownIds();
                if (ids != null) out.addAll(ids);
            } catch (Throwable ignored) {
            }
        }
        return out;
    }
}
