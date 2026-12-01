package com.aetherianartificer.abouttime.api.v1.model;

public record DayTimeSnapshot(
        long dayTime,
        long timeOfDay,
        long ticksPerDay,
        long dayTicks,
        long nightTicks,
        double timeScale,
        double dayFraction,
        String phaseId,
        String sourceId
) {
    public static final DayTimeSnapshot DEFAULT = new DayTimeSnapshot(
            0L, 0L, 24000L, 12000L, 12000L, 1.0, 0.0, "dawn", "minecraft");
}
