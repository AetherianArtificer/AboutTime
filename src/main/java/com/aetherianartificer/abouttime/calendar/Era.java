package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;

public record Era(Component name, int startYear, int firstYearDisplayedAs, Direction direction) {

    public enum Direction { ASCENDING, DESCENDING }

    public record Resolved(Era era, int displayedYear) {}

    public static Era of(Component name, int startYear) {
        return new Era(name, startYear, 1, Direction.ASCENDING);
    }

    public Era(Component name, int startYear, int firstYearDisplayedAs) {
        this(name, startYear, firstYearDisplayedAs, Direction.ASCENDING);
    }
}
