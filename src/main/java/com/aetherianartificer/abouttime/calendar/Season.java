package com.aetherianartificer.abouttime.calendar;

public enum Season {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER;

    public String translationKey() {
        return switch (this) {
            case SPRING -> "abouttime.calendar.season.spring";
            case SUMMER -> "abouttime.calendar.season.summer";
            case AUTUMN -> "abouttime.calendar.season.autumn";
            case WINTER -> "abouttime.calendar.season.winter";
        };
    }
}
