package com.aetherianartificer.abouttime.calendar;

import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.Set;

public interface DynamicProfileSource {

    Optional<CalendarProfile> tryBuild(ResourceLocation id);

    default Set<ResourceLocation> knownIds() {
        return Set.of();
    }
}
