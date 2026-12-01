package com.aetherianartificer.abouttime.calendar;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class CalendarProfileChoices {
    public static final String AUTO = "auto";

    private CalendarProfileChoices() {}

    public static List<String> listAll() {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        ids.add(AUTO);
        for (CalendarProfile profile : CalendarProfileRegistry.all()) {
            ids.add(profile.id().toString());
        }
        for (ResourceLocation rl : DynamicProfileSources.listKnownIds()) {
            ids.add(rl.toString());
        }
        return new ArrayList<>(ids);
    }
}
