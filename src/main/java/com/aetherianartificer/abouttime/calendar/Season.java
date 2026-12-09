package com.aetherianartificer.abouttime.calendar;

public enum Season {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER;

    public String translationKey() {
        return switch (this) {
            case SPRING -> "abouttime.season.spring";
            case SUMMER -> "abouttime.season.summer";
            case AUTUMN -> "abouttime.season.autumn";
            case WINTER -> "abouttime.season.winter";
        };
    }
}
