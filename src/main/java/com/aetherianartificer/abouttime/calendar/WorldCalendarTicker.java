package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.impl.v1.AboutTimeEvents;
import com.aetherianartificer.abouttime.api.v1.event.CalendarRolloverEvent;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneBridge;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.Random;

public final class WorldCalendarTicker {
    private static final long TICKS_PER_DAY = 24000L;
    private static final long REBASE_THRESHOLD_TICKS = TICKS_PER_DAY * 7L;
    private static final int DATE_CHECK_TICKS = 40;
    private static CalendarDate lastSentDate;
    /** The world was created this session, so its start date may still be re-rolled on its first day. */
    private static boolean freshWorld;
    /** Set by a Switchboard change (any thread), handled on the next server tick. */
    private static volatile boolean startDateChanged;
    private static volatile boolean calendarChanged;

    private WorldCalendarTicker() {}

    public static void resetSessionState() {
        lastSentDate = null;
        freshWorld = false;
        startDateChanged = false;
        calendarChanged = false;
    }

    /**
     * The start-date settings changed (typically in the setup wizard, which opens after the first tick has
     * already rolled the date). A world created this session that has not yet played a full day is re-rolled.
     */
    public static void onStartDateSettingsChanged() {
        startDateChanged = true;
    }

    /** Settings that change the shown date, season or profile changed: resync clients next tick. */
    public static void onCalendarSettingsChanged() {
        calendarChanged = true;
    }

    private static long initializeCalendar(MinecraftServer server, ServerLevel overworld,
                                           WorldCalendarSavedData data, long current) {
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        int dpy = (profile != null && profile.daysPerYear() > 0) ? profile.daysPerYear() : 360;

        freshWorld = current < TICKS_PER_DAY && !CalendarCompat.isSeasonalModLoaded();
        boolean wantsRandom = AboutTimeSettings.randomizeStart() && freshWorld;

        if (wantsRandom) {
            int min = AboutTimeSettings.startYearMin();
            int max = AboutTimeSettings.startYearMax();
            if (max < min) max = min;

            Random rng = new Random();
            int year = (max == min) ? min : min + rng.nextInt(max - min + 1);
            int dayOfYear = rng.nextInt(dpy);

            long timeOfDay = Math.floorMod(current, TICKS_PER_DAY);
            long newDayTime = (long) dayOfYear * TICKS_PER_DAY + timeOfDay;
            overworld.setDayTime(newDayTime);
            data.setWorldDayCounter(dayOfYear);
            data.setEpochYearOffset(year);

            AboutTime.LOGGER.info("[Calendar] Fresh world: rolled start = year {}, day-of-year {} (dpy={})",
                    year, dayOfYear + 1, dpy);
            return newDayTime;
        }

        long elapsedDays = Math.max(0L, current / TICKS_PER_DAY);
        if (elapsedDays > 0L && data.worldDayCounter() == 0L) {
            data.setWorldDayCounter(elapsedDays);
            AboutTime.LOGGER.info("[Calendar] Seeded worldDayCounter to {} from existing dayTime", elapsedDays);
        }
        return current;
    }

    /** Rolls a fresh world's start date again from the current settings, or puts it back on day one. */
    private static long rerollStart(MinecraftServer server, ServerLevel overworld,
                                    WorldCalendarSavedData data, long current) {
        long timeOfDay = Math.floorMod(current, TICKS_PER_DAY);
        long next;
        if (AboutTimeSettings.randomizeStart()) {
            next = initializeCalendar(server, overworld, data, timeOfDay);
        } else {
            overworld.setDayTime(timeOfDay);
            data.setWorldDayCounter(0L);
            data.setEpochYearOffset(WorldCalendarSavedData.DEFAULT_EPOCH_YEAR_OFFSET);
            next = timeOfDay;
            AboutTime.LOGGER.info("[Calendar] Fresh world: random start turned off, back to day one");
        }
        // Rebase so the jump is not counted as days passing.
        if (data.hasLastSample()) data.advance(next, 0L, 0);
        return next;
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
                current = rerollStart(server, overworld, data, current);
                calendarChanged = true;
            }
        }
        if (calendarChanged) {
            calendarChanged = false;
            SeasonClock.invalidateCache();
            AboutTime.broadcastCalendarSync(server);
            AboutTime.broadcastMarkersSync(server);
        }

        if (!data.realClockCatchupApplied()) {
            data.markRealClockCatchupApplied();
            if (AboutTimeCalendar.isRealClockMode(server)) {
                int catchupDays = data.applyRealClockCatchup();
                if (catchupDays > 0) {
                    AboutTime.LOGGER.info("[Calendar] Real-clock catch-up: advanced worldDayCounter by {} real day{}",
                            catchupDays, catchupDays == 1 ? "" : "s");
                    AgeableCatchup.applyBulkCatchup(server, catchupDays);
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
