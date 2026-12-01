package com.aetherianartificer.abouttime.events;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CalendarEventRegistry {
    private static volatile Map<ResourceLocation, CalendarEventDef> EVENTS = Map.of();

    private CalendarEventRegistry() {}

    static void replaceAll(Map<ResourceLocation, CalendarEventDef> next) {
        EVENTS = Map.copyOf(new LinkedHashMap<>(next));
    }

    @Nullable
    public static CalendarEventDef byId(ResourceLocation id) {
        return id == null ? null : EVENTS.get(id);
    }

    public static List<CalendarEventDef> all() {
        return List.copyOf(EVENTS.values());
    }
}
