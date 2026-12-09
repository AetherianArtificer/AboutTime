package com.aetherianartificer.abouttime.compat.time;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.time.DayLengthProviders;
import net.minecraft.world.level.Level;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

public final class TimeControlBridge {
    public static final String HOURGLASS_MOD_ID = "hourglass";
    public static final String TIMECONTROL_MOD_ID = "timecontrol";
    public static final String BETTERDAYS_MOD_ID = "betterdays";

    private TimeControlBridge() {}

    public static boolean isExternalTimeModLoaded() {
        return ModCompat.isLoaded(HOURGLASS_MOD_ID)
                || ModCompat.isLoaded(TIMECONTROL_MOD_ID)
                || ModCompat.isLoaded(BETTERDAYS_MOD_ID);
    }

    public static void registerAll() {
        if (ModCompat.isLoaded(HOURGLASS_MOD_ID)) {
            DayLengthProviders.register(HOURGLASS_MOD_ID, 200, TimeControlBridge::readHourglass);
            AboutTime.LOGGER.info("[Compat] Registered read-only Hourglass day-length bridge");
        }
        if (ModCompat.isLoaded(TIMECONTROL_MOD_ID)) {
            DayLengthProviders.register(TIMECONTROL_MOD_ID, 180, TimeControlBridge::readTimeControl);
            AboutTime.LOGGER.info("[Compat] Registered read-only Time Control day-length bridge");
        }
        if (ModCompat.isLoaded(BETTERDAYS_MOD_ID)) {
            DayLengthProviders.register(BETTERDAYS_MOD_ID, 160, TimeControlBridge::readBetterDays);
            AboutTime.LOGGER.info("[Compat] Registered read-only Better Days day-length bridge");
        }
    }

    private static Optional<DayLengthProviders.DayLength> readHourglass(Level level) {
        try {
            Class<?> cfgClass = Class.forName("net.lavabucket.hourglass.config.HourglassConfig");
            Field serverConfigField = cfgClass.getField("SERVER_CONFIG");
            Object serverCfg = serverConfigField.get(null);
            if (serverCfg == null) return Optional.empty();
            double daySpeed = readNumericGetter(serverCfg, "daySpeed", 1.0);
            double nightSpeed = readNumericGetter(serverCfg, "nightSpeed", 1.0);
            if (daySpeed <= 0.0 || nightSpeed <= 0.0) return Optional.empty();
            long dayTicks = Math.max(1L, Math.round(12000.0 / daySpeed));
            long nightTicks = Math.max(1L, Math.round(12000.0 / nightSpeed));
            long total = dayTicks + nightTicks;
            double avgScale = 24000.0 / (double) total;
            return Optional.of(new DayLengthProviders.DayLength(HOURGLASS_MOD_ID, total, dayTicks, nightTicks, avgScale));
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    private static Optional<DayLengthProviders.DayLength> readTimeControl(Level level) {
        try {
            String[] candidates = {
                    "org.eu.hanana.reimu.mc.timecontrol.Config",
                    "com.daderpduck.timecontrol.Config",
                    "com.daderpduck.timecontrol.TimeControlConfig"
            };
            for (String name : candidates) {
                try {
                    Class<?> cfg = Class.forName(name);
                    double dayMin = readStaticConfigNumber(cfg, "dayLengthMinutes", "day_length_minutes", -1.0);
                    double nightMin = readStaticConfigNumber(cfg, "nightLengthMinutes", "night_length_minutes", -1.0);
                    if (dayMin > 0 && nightMin > 0) {
                        long dayTicks = Math.max(1L, Math.round(dayMin * 1200.0));
                        long nightTicks = Math.max(1L, Math.round(nightMin * 1200.0));
                        long total = dayTicks + nightTicks;
                        return Optional.of(new DayLengthProviders.DayLength(
                                TIMECONTROL_MOD_ID, total, dayTicks, nightTicks, 24000.0 / (double) total));
                    }
                } catch (ClassNotFoundException ignored) {}
            }
            return Optional.empty();
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    private static Optional<DayLengthProviders.DayLength> readBetterDays(Level level) {
        try {
            String[] candidates = {
                    "betterdays.config.ConfigHandler$Common",
                    "com.github.wendall911.betterdays.config.ConfigHandler$Common"
            };
            for (String name : candidates) {
                try {
                    Class<?> cfg = Class.forName(name);
                    double daySpeed = readStaticConfigNumber(cfg, "daySpeed", "DAY_SPEED", -1.0);
                    double nightSpeed = readStaticConfigNumber(cfg, "nightSpeed", "NIGHT_SPEED", -1.0);
                    if (daySpeed > 0 && nightSpeed > 0) {
                        long dayTicks = Math.max(1L, Math.round(12000.0 / daySpeed));
                        long nightTicks = Math.max(1L, Math.round(12000.0 / nightSpeed));
                        long total = dayTicks + nightTicks;
                        return Optional.of(new DayLengthProviders.DayLength(
                                BETTERDAYS_MOD_ID, total, dayTicks, nightTicks, 24000.0 / (double) total));
                    }
                } catch (ClassNotFoundException ignored) {}
            }
            return Optional.empty();
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    private static double readNumericGetter(Object target, String fieldOrMethod, double fallback) {
        try {
            Field f = target.getClass().getField(fieldOrMethod);
            Object val = f.get(target);
            if (val instanceof Number n) return n.doubleValue();
            if (val != null) {
                Method get = val.getClass().getMethod("get");
                Object inner = get.invoke(val);
                if (inner instanceof Number n) return n.doubleValue();
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    private static double readStaticConfigNumber(Class<?> cls, String nameA, String nameB, double fallback) {
        for (String name : new String[]{nameA, nameB}) {
            try {
                Method m = cls.getMethod(name);
                Object val = m.invoke(null);
                if (val instanceof Number n) return n.doubleValue();
                if (val != null) {
                    Method get = val.getClass().getMethod("get");
                    Object inner = get.invoke(val);
                    if (inner instanceof Number n) return n.doubleValue();
                }
            } catch (Throwable ignored) {}
            try {
                Field f = cls.getField(name);
                Object val = f.get(null);
                if (val instanceof Number n) return n.doubleValue();
                if (val != null) {
                    Method get = val.getClass().getMethod("get");
                    Object inner = get.invoke(val);
                    if (inner instanceof Number n) return n.doubleValue();
                }
            } catch (Throwable ignored) {}
        }
        return fallback;
    }
}
