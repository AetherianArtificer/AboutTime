package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.server.level.ServerLevel;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public final class EclipticBridge {

    private static volatile boolean probeAttempted = false;
    private static volatile boolean probeOk = false;
    private static Method getNowSolarTerm;
    private static Method solarTermGetSeason;
    private static Object eclipticUtilInstance;
    private static Method instanceGetSeason;
    private static Method getNowSolarDay;
    private static Field lastingDaysField;
    private static Method configValueGet;
    private static Map<String, Season> seasonByName;

    private EclipticBridge() {}

    public record EclipticState(int absDay, int termLength, Season season) {}

    public static Optional<Season> currentSeason(ServerLevel level) {
        if (level == null) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return Optional.empty();
        if (!ensureProbe()) return Optional.empty();
        try {
            if (getNowSolarTerm != null && solarTermGetSeason != null) {
                Object term = getNowSolarTerm.invoke(null, level);
                if (term != null) {
                    Object season = solarTermGetSeason.invoke(term);
                    if (season instanceof Enum<?> e) {
                        return Optional.ofNullable(seasonByName.get(e.name()));
                    }
                }
            }
            if (instanceGetSeason != null && eclipticUtilInstance != null) {
                Object season = instanceGetSeason.invoke(eclipticUtilInstance, level);
                if (season instanceof Enum<?> e) {
                    return Optional.ofNullable(seasonByName.get(e.name()));
                }
            }
        } catch (Throwable ignored) {
        }
        return Optional.empty();
    }

    public static Optional<EclipticState> currentState(ServerLevel level) {
        if (level == null) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return Optional.empty();
        if (!ensureProbe()) return Optional.empty();
        if (getNowSolarTerm == null || getNowSolarDay == null) return Optional.empty();
        try {
            Object term = getNowSolarTerm.invoke(null, level);
            if (term == null) return Optional.empty();
            if (term instanceof Enum<?> te && "NONE".equals(te.name())) return Optional.empty();
            OptionalInt termLen = configTermLength();
            if (termLen.isEmpty()) return Optional.empty();
            int absDay = ((Number) getNowSolarDay.invoke(null, level)).intValue();
            Season season = null;
            if (solarTermGetSeason != null) {
                Object seasonObj = solarTermGetSeason.invoke(term);
                if (seasonObj instanceof Enum<?> se) season = seasonByName.get(se.name());
            }
            return Optional.of(new EclipticState(absDay, termLen.getAsInt(), season));
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    public static OptionalInt configTermLength() {
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return OptionalInt.empty();
        if (!ensureProbe()) return OptionalInt.empty();
        if (lastingDaysField == null) return OptionalInt.empty();
        try {
            Object value = lastingDaysField.get(null);
            if (value == null) return OptionalInt.empty();
            if (configValueGet == null) configValueGet = value.getClass().getMethod("get");
            Object got = configValueGet.invoke(value);
            int termLen = ((Number) got).intValue();
            return termLen > 0 ? OptionalInt.of(termLen) : OptionalInt.empty();
        } catch (Throwable ignored) {
            return OptionalInt.empty();
        }
    }

    private static synchronized boolean ensureProbe() {
        if (probeAttempted) return probeOk;
        probeAttempted = true;
        try {
            Class<?> util = Class.forName("com.teamtea.eclipticseasons.api.util.EclipticUtil");
            Class<?> levelCls = Class.forName("net.minecraft.world.level.Level");
            try {
                getNowSolarTerm = util.getMethod("getNowSolarTerm", levelCls);
            } catch (NoSuchMethodException ignored) {}

            try {
                Class<?> solarTermCls = Class.forName("com.teamtea.eclipticseasons.api.constant.solar.SolarTerm");
                try {
                    solarTermGetSeason = solarTermCls.getMethod("getSeason");
                } catch (NoSuchMethodException ignored) {}
            } catch (Throwable ignored) {}

            try {
                getNowSolarDay = util.getMethod("getNowSolarDay", levelCls);
            } catch (NoSuchMethodException ignored) {}

            try {
                Class<?> seasonCfg = Class.forName("com.teamtea.eclipticseasons.config.CommonConfig$Season");
                lastingDaysField = seasonCfg.getField("lastingDaysOfEachTerm");
            } catch (Throwable ignored) {}

            try {
                java.lang.reflect.Field inst = util.getField("INSTANCE");
                eclipticUtilInstance = inst.get(null);
            } catch (Throwable ignored) {}
            if (eclipticUtilInstance != null) {
                try {
                    instanceGetSeason = util.getMethod("getSeason", levelCls);
                } catch (NoSuchMethodException ignored) {}
            }

            seasonByName = new HashMap<>();
            seasonByName.put("SPRING", Season.SPRING);
            seasonByName.put("SUMMER", Season.SUMMER);
            seasonByName.put("AUTUMN", Season.AUTUMN);
            seasonByName.put("WINTER", Season.WINTER);

            probeOk = getNowSolarTerm != null || instanceGetSeason != null;
        } catch (Throwable t) {
            AboutTime.LOGGER.info("[Calendar] Ecliptic Seasons bridge unavailable: {}", t.getMessage());
            probeOk = false;
        }
        return probeOk;
    }
}
