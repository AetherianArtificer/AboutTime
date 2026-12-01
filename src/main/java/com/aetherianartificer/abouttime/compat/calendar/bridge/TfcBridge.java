package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public final class TfcBridge {

    public record TfcState(long absDay, int daysInMonth, @Nullable Season season) {}

    private static final Map<String, Season> SEASONS = Map.of(
            "SPRING", Season.SPRING,
            "SUMMER", Season.SUMMER,
            "FALL", Season.AUTUMN,
            "AUTUMN", Season.AUTUMN,
            "WINTER", Season.WINTER);

    private static volatile boolean probeAttempted = false;
    private static volatile boolean probeOk = false;
    private static Object serverCalendar;
    private static Method getTotalCalendarDays;
    private static Method getCalendarDaysInMonth;
    @Nullable private static Object[] months;
    @Nullable private static Method monthSeason;

    private TfcBridge() {}

    public static Optional<TfcState> currentState(ServerLevel level) {
        if (level == null) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)) return Optional.empty();
        if (!ensureProbe()) return Optional.empty();
        try {
            long absDay = ((Number) getTotalCalendarDays.invoke(serverCalendar)).longValue();
            int daysInMonth = ((Number) getCalendarDaysInMonth.invoke(serverCalendar)).intValue();
            if (daysInMonth <= 0) return Optional.empty();
            int month0 = (int) Math.floorMod(Math.floorDiv(absDay, (long) daysInMonth), 12L);
            return Optional.of(new TfcState(absDay, daysInMonth, seasonOf(month0)));
        } catch (Throwable t) {
            return Optional.empty();
        }
    }

    public static OptionalInt daysInMonth() {
        if (!ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)) return OptionalInt.empty();
        if (!ensureProbe()) return OptionalInt.empty();
        try {
            int days = ((Number) getCalendarDaysInMonth.invoke(serverCalendar)).intValue();
            return days > 0 ? OptionalInt.of(days) : OptionalInt.empty();
        } catch (Throwable t) {
            return OptionalInt.empty();
        }
    }

    public static int springStartMonth() {
        if (!ensureProbe() || months == null || monthSeason == null) return 2;
        for (int m = 0; m < 12; m++) {
            if (seasonOf(m) == Season.SPRING && seasonOf(Math.floorMod(m - 1, 12)) != Season.SPRING) return m;
        }
        return 2;
    }

    @Nullable
    private static Season seasonOf(int month0) {
        if (months == null || monthSeason == null || month0 < 0 || month0 >= months.length) return null;
        try {
            Object season = monthSeason.invoke(months[month0]);
            return season instanceof Enum<?> e ? SEASONS.get(e.name()) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static synchronized boolean ensureProbe() {
        if (probeAttempted) return probeOk;
        probeAttempted = true;
        try {
            Class<?> calendars = Class.forName("net.dries007.tfc.util.calendar.Calendars");
            serverCalendar = calendars.getField("SERVER").get(null);
            if (serverCalendar == null) return probeOk = false;
            Class<?> calendarCls = serverCalendar.getClass();
            getTotalCalendarDays = calendarCls.getMethod("getTotalCalendarDays");
            getCalendarDaysInMonth = calendarCls.getMethod("getCalendarDaysInMonth");
            try {
                Class<?> month = Class.forName("net.dries007.tfc.util.calendar.Month");
                months = month.getEnumConstants();
                monthSeason = month.getMethod("getSeason");
            } catch (Throwable ignored) {
            }
            probeOk = true;
        } catch (Throwable t) {
            AboutTime.LOGGER.info("[Calendar] TFC bridge unavailable: {}", t.toString());
            probeOk = false;
        }
        return probeOk;
    }
}
