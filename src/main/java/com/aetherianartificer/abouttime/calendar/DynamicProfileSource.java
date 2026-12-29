package com.aetherianartificer.abouttime.calendar;

import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.Set;

public interface DynamicProfileSource {

    Optional<CalendarProfile> tryBuild(ResourceLocation id);

    /** {@code townsteadLayout} asks for the months and week length Townstead used, for worlds imported from it. */
    default Optional<CalendarProfile> tryBuild(ResourceLocation id, boolean townsteadLayout) {
        return tryBuild(id);
    }

    default Set<ResourceLocation> knownIds() {
        return Set.of();
    }
}
