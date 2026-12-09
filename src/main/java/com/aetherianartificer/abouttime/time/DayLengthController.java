package com.aetherianartificer.abouttime.time;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.compat.time.TimeControlBridge;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class DayLengthController {
    private static final long TICKS_PER_HALF_DAY = 12000L;
    private static final long TICKS_PER_DAY = 24000L;
    private static final int DEFAULT_HALF_DAY_MINUTES = 10;

    private static long lastDayTime = Long.MIN_VALUE;
    private static double tickAccumulator = 0.0;

    private DayLengthController() {}

    public static void register() {
        DayLengthProviders.register(AboutTime.MOD_ID, 50, DayLengthController::currentLength);
    }

    public static void resetSessionState() {
        lastDayTime = Long.MIN_VALUE;
        tickAccumulator = 0.0;
    }

    public static void tick(MinecraftServer server) {
        if (server == null || TimeControlBridge.isExternalTimeModLoaded()) {
            resetSessionState();
            return;
        }
        int dayMin = AboutTimeSettings.dayLengthMinutes();
        int nightMin = AboutTimeSettings.nightLengthMinutes();
        if (dayMin == DEFAULT_HALF_DAY_MINUTES && nightMin == DEFAULT_HALF_DAY_MINUTES) {
            resetSessionState();
            return;
        }
        ServerLevel overworld = server.overworld();
        if (overworld == null || !overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            resetSessionState();
            return;
        }

        long current = overworld.getDayTime();
        if (lastDayTime == Long.MIN_VALUE || current != lastDayTime + 1L) {
            lastDayTime = current;
            tickAccumulator = 0.0;
            return;
        }

        long tod = Math.floorMod(current, TICKS_PER_DAY);
        double targetMin = (tod < TICKS_PER_HALF_DAY) ? dayMin : nightMin;
        double rate = (double) DEFAULT_HALF_DAY_MINUTES / Math.max(1.0, targetMin);
        tickAccumulator += rate - 1.0;

        long adjusted = current;
        if (tickAccumulator <= -1.0) {
            // Hold dayTime back by one tick so longer days/nights stretch smoothly without pausing world ticks.
            adjusted = lastDayTime;
            tickAccumulator += 1.0;
        } else if (tickAccumulator >= 1.0) {
            long extra = (long) Math.floor(tickAccumulator);
            adjusted = current + extra;
            tickAccumulator -= extra;
        }

        if (adjusted != current) {
            overworld.setDayTime(adjusted);
        }
        lastDayTime = adjusted;
    }

    private static Optional<DayLengthProviders.DayLength> currentLength(Level level) {
        if (TimeControlBridge.isExternalTimeModLoaded()) return Optional.empty();
        int dayMin = AboutTimeSettings.dayLengthMinutes();
        int nightMin = AboutTimeSettings.nightLengthMinutes();
        if (dayMin == DEFAULT_HALF_DAY_MINUTES && nightMin == DEFAULT_HALF_DAY_MINUTES) {
            return Optional.empty();
        }
        long dayTicks = Math.max(1200L, (long) dayMin * 1200L);
        long nightTicks = Math.max(1200L, (long) nightMin * 1200L);
        long total = dayTicks + nightTicks;
        return Optional.of(new DayLengthProviders.DayLength(
                AboutTime.MOD_ID, total, dayTicks, nightTicks, 24000.0 / (double) total));
    }

    public static int realSecondsUntilNextTransition(Level level) {
        if (level == null) return 0;
        long tod = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        boolean isDay = tod < TICKS_PER_HALF_DAY;
        long ticksLeft = isDay ? (TICKS_PER_HALF_DAY - tod) : (TICKS_PER_DAY - tod);
        DayLengthProviders.DayLength len = DayLengthProviders.current(level);
        long realHalfTicks = isDay ? len.dayTicks() : len.nightTicks();
        double realTicksLeft = ticksLeft * ((double) realHalfTicks / (double) TICKS_PER_HALF_DAY);
        return (int) Math.max(0L, Math.round(realTicksLeft / 20.0));
    }

    public static boolean isDaytime(Level level) {
        if (level == null) return true;
        return Math.floorMod(level.getDayTime(), TICKS_PER_DAY) < TICKS_PER_HALF_DAY;
    }
}
