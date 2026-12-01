package com.aetherianartificer.abouttime.time;

public enum DayPhase {
    DAWN("dawn", 23000, 1000),
    MORNING("morning", 1000, 5000),
    NOON("noon", 5000, 7500),
    AFTERNOON("afternoon", 7500, 11500),
    DUSK("dusk", 11500, 13500),
    NIGHT("night", 13500, 17500),
    MIDNIGHT("midnight", 17500, 23000);

    private final String id;
    private final int startTick;
    private final int endTick;

    DayPhase(String id, int startTick, int endTick) {
        this.id = id;
        this.startTick = startTick;
        this.endTick = endTick;
    }

    public String id() { return id; }

    public String translationKey() { return "abouttime.day_phase." + id; }

    public static DayPhase fromTimeOfDay(long timeOfDay) {
        long t = Math.floorMod(timeOfDay, 24000L);
        if (t >= 23000L || t < 1000L) return DAWN;
        if (t < 5000L) return MORNING;
        if (t < 7500L) return NOON;
        if (t < 11500L) return AFTERNOON;
        if (t < 13500L) return DUSK;
        if (t < 17500L) return NIGHT;
        return MIDNIGHT;
    }

    public static String formatClock(long timeOfDay, boolean use24Hour) {
        long t = Math.floorMod(timeOfDay, 24000L);
        int totalMinutes = (int) ((t * 1440L) / 24000L);
        int hour24 = (6 + totalMinutes / 60) % 24;
        int minute = totalMinutes % 60;
        if (use24Hour) {
            return String.format("%02d:%02d", hour24, minute);
        }
        int hour12 = hour24 % 12;
        if (hour12 == 0) hour12 = 12;
        String suffix = hour24 < 12 ? "AM" : "PM";
        return String.format("%d:%02d %s", hour12, minute, suffix);
    }
}
