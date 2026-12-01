package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class CalendarProfileBuilder {
    private CalendarProfileBuilder() {}

    public static CalendarProfile uniform(
            ResourceLocation id,
            String displayKey,
            String displayFallback,
            int daysPerWeek,
            String[] monthNames,
            int daysPerMonth,
            @Nullable String yearSuffix
    ) {
        if (monthNames == null || monthNames.length == 0 || daysPerMonth <= 0) {
            throw new IllegalArgumentException("monthNames empty or daysPerMonth <= 0");
        }
        List<MonthDef> months = new ArrayList<>(monthNames.length);
        for (String name : monthNames) {
            String safe = (name == null || name.isBlank()) ? "Month" : name;
            months.add(new MonthDef(Component.literal(safe), daysPerMonth));
        }
        Component displayName = Component.translatableWithFallback(displayKey, displayFallback);
        Component suffixComponent = (yearSuffix == null || yearSuffix.isBlank())
                ? null : Component.literal(yearSuffix);
        return new CalendarProfile(id, displayName, daysPerWeek, months, suffixComponent);
    }
}
