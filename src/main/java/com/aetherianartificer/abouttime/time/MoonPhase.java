package com.aetherianartificer.abouttime.time;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.Locale;

public enum MoonPhase {
    FULL_MOON(15),
    WANING_GIBBOUS(11),
    LAST_QUARTER(7),
    WANING_CRESCENT(3),
    NEW_MOON(0),
    WAXING_CRESCENT(3),
    FIRST_QUARTER(7),
    WAXING_GIBBOUS(11);

    private final int redstonePower;

    MoonPhase(int redstonePower) {
        this.redstonePower = redstonePower;
    }

    public int redstonePower() {
        return redstonePower;
    }

    public String translationKey() {
        return "abouttime.moon_phase." + name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }

    public static MoonPhase forDay(long dayIndex) {
        MoonPhase[] values = values();
        return values[(int) Math.floorMod(dayIndex, values.length)];
    }

    public static MoonPhase forLevel(Level level) {
        if (level == null) return FULL_MOON;
        // Delegates to Level#getMoonPhase so mods overriding DimensionType#moonPhase are respected.
        return forDay(level.getMoonPhase());
    }
}
