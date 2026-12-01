package com.aetherianartificer.abouttime.api.v1.model;

public record SeasonSnapshot(
        String provider,
        String season,
        double phase,
        int yearDays
) {}
