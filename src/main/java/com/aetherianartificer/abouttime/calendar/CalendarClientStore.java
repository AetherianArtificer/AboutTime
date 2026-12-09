package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CalendarClientStore {

    public record MonthSpec(String key, String fallback, int days) {
        public Component nameComponent() { return ComponentSync.reconstruct(key, fallback); }
    }

    public record WeekdaySpec(String longKey, String longFallback, String shortKey, String shortFallback) {
        public Component longComponent()  { return ComponentSync.reconstruct(longKey, longFallback); }
        public Component shortComponent() { return ComponentSync.reconstruct(shortKey, shortFallback); }
    }

    public record EraSpec(String nameKey, String nameFallback, int startYear, int firstYearDisplayedAs, int direction) {
        public Component nameComponent() { return ComponentSync.reconstruct(nameKey, nameFallback); }
        public boolean isDescending() { return direction == 1; }
    }

    public record EraResolved(EraSpec era, int displayedYear) {
        public Component nameComponent() { return era.nameComponent(); }
    }

    public record Snapshot(
            long worldDay,
            int year,
            int monthIndex,
            int dayOfMonth,
            int dayOfYear,
            int dayOfWeek,
            String monthKey,
            String monthFallback,
            String profileKey,
            String profileFallback,
            String seasonKey,
            int daysPerWeek,
            int epochYearOffset,
            String yearSuffixKey,
            String yearSuffixFallback,
            List<MonthSpec> months,
            List<WeekdaySpec> weekdays,
            List<EraSpec> eras,
            List<LeapRule> leapRules
    ) {
        public Component monthComponent() { return ComponentSync.reconstruct(monthKey, monthFallback); }
        public Component profileComponent() { return ComponentSync.reconstruct(profileKey, profileFallback); }
        public Component yearSuffixComponent() { return ComponentSync.reconstruct(yearSuffixKey, yearSuffixFallback); }
        public Component seasonComponent() {
            if (seasonKey == null || seasonKey.isEmpty()) return Component.empty();
            return Component.translatable(seasonKey);
        }
        public boolean hasSeason() { return seasonKey != null && !seasonKey.isEmpty(); }
        public boolean hasYearSuffix() {
            return (yearSuffixKey != null && !yearSuffixKey.isEmpty())
                    || (yearSuffixFallback != null && !yearSuffixFallback.isEmpty());
        }
        public int daysPerYear() {
            int total = 0;
            for (MonthSpec m : months) total += m.days();
            return total;
        }
        public boolean hasWeekdays() { return weekdays != null && !weekdays.isEmpty(); }
        public boolean hasEras() { return eras != null && !eras.isEmpty(); }
        public boolean hasLeapRules() { return leapRules != null && !leapRules.isEmpty(); }
        public List<MonthDef> engineMonths() { return engineMonthsFor(this); }
        public int daysInYear(int y) { return LeapEngine.daysInYear(engineMonths(), leapRules, y); }
        public int daysInMonth(int y, int m) { return LeapEngine.daysInMonth(engineMonths(), leapRules, y, m); }
        public List<MonthDef> monthsForYear(int y) { return LeapEngine.layoutForYear(engineMonths(), leapRules, y).months(); }
        public int daysBeforeMonth(int y, int m) { return LeapEngine.daysBeforeMonth(engineMonths(), leapRules, y, m); }

        // Anchored to today so season-mod years and stretched profiles stay aligned across year boundaries.
        public long worldDayAtYearStart(int displayYear) {
            return LeapEngine.worldDayAtYearStart(engineMonths(), leapRules, displayYear, epochYearOffset) - todayShiftFor(this);
        }

        @Nullable
        public EraResolved resolveEra(int y) {
            if (!hasEras()) return null;
            int chosenIdx = 0;
            for (int i = 0; i < eras.size(); i++) {
                if (eras.get(i).startYear() <= y) chosenIdx = i;
                else break;
            }
            EraSpec chosen = eras.get(chosenIdx);
            EraSpec next = (chosenIdx + 1 < eras.size()) ? eras.get(chosenIdx + 1) : null;
            int displayed;
            if (chosen.isDescending() && next != null) {
                displayed = next.startYear() - y - 1 + chosen.firstYearDisplayedAs();
            } else {
                displayed = y - chosen.startYear() + chosen.firstYearDisplayedAs();
            }
            return new EraResolved(chosen, displayed);
        }
    }

    private static volatile @Nullable Snapshot current;
    private static volatile @Nullable Snapshot lastEngineSnap;
    private static volatile List<MonthDef> lastEngineMonths = List.of();
    private static volatile long lastShiftWorldDay = Long.MIN_VALUE;
    private static volatile @Nullable Snapshot lastShiftSnap;

    private static final long REAL_DATE_CACHE_NANOS = 60_000_000_000L;
    private static volatile long festiveRealCheckedNanos = Long.MIN_VALUE;
    private static volatile boolean festiveRealCached = false;

    static List<MonthDef> engineMonthsFor(Snapshot snap) {
        if (lastEngineSnap == snap) return lastEngineMonths;
        List<MonthDef> built = new ArrayList<>(snap.months().size());
        for (MonthSpec m : snap.months()) built.add(new MonthDef(m.nameComponent(), m.days()));
        List<MonthDef> immutable = List.copyOf(built);
        lastEngineMonths = immutable;
        lastEngineSnap = snap;
        return immutable;
    }

    static long todayShiftFor(Snapshot snap) {
        if (lastShiftSnap == snap) return lastShiftWorldDay;
        long todayStart = LeapEngine.worldDayAtYearStart(engineMonthsFor(snap), snap.leapRules(), snap.year(), snap.epochYearOffset());
        long shift = todayStart + (snap.dayOfYear() - 1) - snap.worldDay();
        lastShiftWorldDay = shift;
        lastShiftSnap = snap;
        return shift;
    }

    private CalendarClientStore() {}

    public static void setFrom(CalendarSyncPayload payload) {
        List<MonthSpec> months = new ArrayList<>(payload.monthKeys().size());
        for (int i = 0; i < payload.monthKeys().size(); i++) {
            months.add(new MonthSpec(
                    payload.monthKeys().get(i),
                    payload.monthFallbacks().get(i),
                    payload.monthDays().get(i)));
        }
        List<WeekdaySpec> weekdays = new ArrayList<>(payload.weekdayLongKeys().size());
        for (int i = 0; i < payload.weekdayLongKeys().size(); i++) {
            weekdays.add(new WeekdaySpec(
                    payload.weekdayLongKeys().get(i),
                    payload.weekdayLongFallbacks().get(i),
                    payload.weekdayShortKeys().get(i),
                    payload.weekdayShortFallbacks().get(i)));
        }
        List<EraSpec> eras = new ArrayList<>(payload.eraNameKeys().size());
        for (int i = 0; i < payload.eraNameKeys().size(); i++) {
            eras.add(new EraSpec(
                    payload.eraNameKeys().get(i),
                    payload.eraNameFallbacks().get(i),
                    payload.eraStartYears().get(i),
                    payload.eraFirstYearDisplayedAs().get(i),
                    payload.eraDirections().get(i)));
        }
        current = new Snapshot(
                payload.worldDay(), payload.year(), payload.monthIndex(), payload.dayOfMonth(),
                payload.dayOfYear(), payload.dayOfWeek(),
                payload.monthKey(), payload.monthFallback(),
                payload.profileKey(), payload.profileFallback(),
                payload.seasonKey(), payload.daysPerWeek(), payload.epochYearOffset(),
                payload.yearSuffixKey(), payload.yearSuffixFallback(),
                months, weekdays, eras,
                payload.leapRules() != null ? payload.leapRules() : List.of()
        );
    }

    @Nullable
    public static Snapshot get() { return current; }

    public static void clear() {
        current = null;
        lastEngineSnap = null;
        lastEngineMonths = List.of();
        lastShiftSnap = null;
    }

    /**
     * Classic Minecraft-style holiday Easter egg: active on Dec 24-26 either by real-world date
     * or by the active in-game 12-month calendar date, unless disabled in client config.
     */
    public static boolean isFestiveHoliday() {
        if (!AboutTimeConfig.isFestiveEasterEgg()) return false;
        long now = System.nanoTime();
        boolean realFestive = festiveRealCached;
        if (festiveRealCheckedNanos == Long.MIN_VALUE || (now - festiveRealCheckedNanos) >= REAL_DATE_CACHE_NANOS) {
            LocalDate real = LocalDate.now();
            realFestive = real.getMonthValue() == 12 && real.getDayOfMonth() >= 24 && real.getDayOfMonth() <= 26;
            festiveRealCached = realFestive;
            festiveRealCheckedNanos = now;
        }
        if (realFestive) return true;
        Snapshot snap = current;
        return snap != null
                && snap.months().size() == 12
                && snap.monthIndex() == 12
                && snap.dayOfMonth() >= 24
                && snap.dayOfMonth() <= 26;
    }
}
