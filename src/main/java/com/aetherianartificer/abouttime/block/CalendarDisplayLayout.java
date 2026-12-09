package com.aetherianartificer.abouttime.block;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum CalendarDisplayLayout implements StringRepresentable {
    CLASSIC("classic"),
    WITH_WEEKDAY("with_weekday"),
    MINIMAL("minimal");

    private final String id;

    CalendarDisplayLayout(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public CalendarDisplayLayout next() {
        CalendarDisplayLayout[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public Component displayName() {
        return Component.translatable("abouttime.calendar.layout." + id);
    }

    public static CalendarDisplayLayout byName(String name) {
        if (name == null || name.isEmpty()) return CLASSIC;
        String lower = name.toLowerCase(Locale.ROOT);
        for (CalendarDisplayLayout l : values()) {
            if (l.id.equals(lower)) return l;
        }
        return CLASSIC;
    }
}
