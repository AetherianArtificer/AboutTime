package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.impl.v1.AboutTimeEvents;
import com.aetherianartificer.abouttime.api.v1.event.CalendarRolloverEvent;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneBridge;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

public final class WorldCalendarTicker {
    private static final long TICKS_PER_DAY = 24000L;
    private static final long REBASE_THRESHOLD_TICKS = TICKS_PER_DAY * 7L;
    private static final int DATE_CHECK_TICKS = 40;
    private static CalendarDate lastSentDate;
    private static boolean freshWorld;
    private static volatile boolean startDateChanged;
    private static volatile boolean calendarChanged;

    private WorldCalendarTicker() {}

    public static void resetSessionState() {
        lastSentDate = null;
        freshWorld = false;
        startDateChanged = false;
        calendarChanged = false;
    }

    public static void onStartDateSettingsChanged() {
        startDateChanged = true;
    }

    public static void onCalendarSettingsChanged() {
        calendarChanged = true;
    }

    private static long initializeCalendar(MinecraftServer server, ServerLevel overworld,
                                           WorldCalendarSavedData data, long current) {
        freshWorld = current < TICKS_PER_DAY && !CalendarCompat.isSeasonalModLoaded();
        if (freshWorld) {
            return applyConfiguredStartDate(server, overworld, data, Math.floorMod(current, TICKS_PER_DAY));
        }

        long elapsedDays = Math.max(0L, current / TICKS_PER_DAY);
        if (elapsedDays > 0L && data.worldDayCounter() == 0L) {
            data.relabelWorldDay(elapsedDays);
            AboutTime.LOGGER.info("[Calendar] Seeded worldDayCounter to {} from existing dayTime", elapsedDays);
        }
        return current;
    }

    private static long applyConfiguredStartDate(MinecraftServer server, ServerLevel overworld,
                                                 WorldCalendarSavedData data, long timeOfDay) {
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        String mode = AboutTimeSettings.startDateMode();

        int year;
        int dayOfYear;

        if (AboutTimeSettings.START_REAL_TODAY.equals(mode)) {
            LocalDate now = LocalDate.now();
            year = now.getYear();
            dayOfYear = resolveDayOfYear(profile, year, now.getMonthValue(), now.getDayOfMonth(), now.getDayOfYear());
        } else if (AboutTimeSettings.START_FIXED.equals(mode)) {
            year = AboutTimeSettings.startYear();
            dayOfYear = resolveDayOfYear(profile, year, AboutTimeSettings.startMonth(), AboutTimeSettings.startDay(), 1);
        } else {
            int min = AboutTimeSettings.startYearMin();
            int max = Math.max(min, AboutTimeSettings.startYearMax());
            Random rng = new Random();
            year = (max == min) ? min : min + rng.nextInt(max - min + 1);
            int dpy = daysInYear(profile, year);
            dayOfYear = rollDayOfYearInSeason(rng, dpy, AboutTimeSettings.startSeason());
        }

        long newDayTime = (long) dayOfYear * TICKS_PER_DAY + timeOfDay;
        overworld.setDayTime(newDayTime);
        data.relabelWorldDay(dayOfYear);
        data.setEpochYearOffset(year);
        if (data.hasLastSample()) data.advance(newDayTime, 0L, 0);

        AboutTime.LOGGER.info("[Calendar] Fresh world ({}): start = year {}, day-of-year {}",
                mode, year, dayOfYear + 1);
        return newDayTime;
    }

    private static int daysInYear(CalendarProfile profile, int year) {
        if (profile == null) return 365;
        int dpy = profile.daysInYear(year);
        return dpy > 0 ? dpy : 365;
    }

    private static int resolveDayOfYear(CalendarProfile profile, int year, int month, int day, int fallbackDoy1Based) {
        if (profile == null) {
            return Math.max(0, fallbackDoy1Based - 1);
        }
        List<MonthDef> ms = profile.monthsForYear(year);
        if (ms.isEmpty()) return 0;
        int clampedMonth = Math.max(1, Math.min(month, ms.size()));
        int maxDay = Math.max(1, ms.get(clampedMonth - 1).days());
        int clampedDay = Math.max(1, Math.min(day, maxDay));
        int acc = 0;
        for (int i = 0; i < clampedMonth - 1; i++) acc += ms.get(i).days();
        return acc + (clampedDay - 1);
    }

    private static int rollDayOfYearInSeason(Random rng, int dpy, String season) {
        if (dpy <= 1) return 0;
        if (season == null || "any".equals(season) || dpy < 4) {
            return rng.nextInt(dpy);
        }
        int q = dpy / 4;
        int start;
        int end;
        switch (season) {
            case "spring" -> { start = 0; end = q; }
            case "summer" -> { start = q; end = q * 2; }
            case "autumn" -> { start = q * 2; end = q * 3; }
            case "winter" -> { start = q * 3; end = dpy; }
            default -> { start = 0; end = dpy; }
        }
        int span = Math.max(1, end - start);
        return start + rng.nextInt(span);
    }

    public static void tick(MinecraftServer server) {
        if (server == null) return;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return;

        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        long current = overworld.getDayTime();

        if (!data.calendarInitialized()) {
            current = initializeCalendar(server, overworld, data, current);
            data.markCalendarInitialized();
        }

        if (startDateChanged) {
            startDateChanged = false;
            if (freshWorld && overworld.getGameTime() < TICKS_PER_DAY) {
                current = applyConfiguredStartDate(server, overworld, data, Math.floorMod(current, TICKS_PER_DAY));
                calendarChanged = true;
            }
        }
        if (calendarChanged) {
            calendarChanged = false;
            SeasonClock.invalidateCache();
            AboutTime.broadcastCalendarSync(server);
            AboutTime.broadcastMarkersSync(server);
        }

        data.lifeTicks(current);

        if (!data.realClockCatchupApplied()) {
            data.markRealClockCatchupApplied();
            if (AboutTimeCalendar.isRealClockMode(server)) {
                int catchupDays = data.applyRealClockCatchup();
                if (catchupDays > 0) {
                    AboutTime.LOGGER.info("[Calendar] Real-clock catch-up: advanced worldDayCounter by {} real day{}",
                            catchupDays, catchupDays == 1 ? "" : "s");
                    AgeableCatchup.applyBulkCatchup(server, catchupDays);
                    com.aetherianartificer.abouttime.compat.mess.BitOfAMessBridge.onOfflineCatchup(server, catchupDays);
                    AboutTime.broadcastCalendarSync(server);
                    AboutTime.broadcastMarkersSync(server);
                    AboutTimeEvents.onDayRollover(server, catchupDays, CalendarRolloverEvent.Cause.REAL_CLOCK_CATCHUP);
                }
            }
        }

        if (!data.hasLastSample()) {
            data.primeSample(current);
            return;
        }

        if (server.getTickCount() % DATE_CHECK_TICKS == 0) {
            CalendarDate today = AboutTimeCalendar.today(server);
            if (lastSentDate != null && !today.equals(lastSentDate)) {
                AboutTime.broadcastCalendarSync(server);
                AboutTime.broadcastMarkersSync(server);
            }
            lastSentDate = today;
        }

        long lastSample = data.lastDayTimeSample();
        long delta = current - lastSample;
        if (delta == 0L) return;

        // Rebase silently on backwards jumps or >1-week teleports (e.g. /time set) so they never age the world.
        if (delta < 0L || delta > REBASE_THRESHOLD_TICKS) {
            data.advance(current, 0L, 0);
            return;
        }

        int daysAdvanced = (int) (Math.floorDiv(current, TICKS_PER_DAY)
                - Math.floorDiv(lastSample, TICKS_PER_DAY));
        data.advance(current, delta, daysAdvanced);
        if (daysAdvanced > 0) {
            SereneBridge.currentState(overworld).ifPresent(s -> data.noteSereneDayOfYear(s.dayOfYear()));
            AgeableCatchup.refreshLastSeenStamps(server);
            AboutTime.broadcastCalendarSync(server);
            AboutTime.broadcastMarkersSync(server);
            // A large single-tick jump crossing one day boundary indicates sleeping through the night.
            CalendarRolloverEvent.Cause cause = (delta > 1000L && daysAdvanced == 1)
                    ? CalendarRolloverEvent.Cause.SLEEP
                    : CalendarRolloverEvent.Cause.NATURAL;
            AboutTimeEvents.onDayRollover(server, daysAdvanced, cause);
        }
    }
}
