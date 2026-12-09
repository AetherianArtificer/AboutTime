package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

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
            long todayStart = LeapEngine.worldDayAtYearStart(engineMonths(), leapRules, year, epochYearOffset);
            long shift = todayStart + (dayOfYear - 1) - worldDay;
            return LeapEngine.worldDayAtYearStart(engineMonths(), leapRules, displayYear, epochYearOffset) - shift;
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

    private static final Map<Snapshot, List<MonthDef>> ENGINE_MONTHS_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    static List<MonthDef> engineMonthsFor(Snapshot snap) {
        List<MonthDef> cached = ENGINE_MONTHS_CACHE.get(snap);
        if (cached != null) return cached;
        List<MonthDef> built = new ArrayList<>(snap.months().size());
        for (MonthSpec m : snap.months()) built.add(new MonthDef(m.nameComponent(), m.days()));
        cached = List.copyOf(built);
        ENGINE_MONTHS_CACHE.put(snap, cached);
        return cached;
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

    public static void clear() { current = null; }

    /**
     * Classic Minecraft-style holiday Easter egg: active on Dec 24-26 either by real-world date
     * or by the active in-game 12-month calendar date, unless disabled in client config.
     */
    public static boolean isFestiveHoliday() {
        if (!AboutTimeConfig.isFestiveEasterEgg()) return false;
        LocalDate real = LocalDate.now();
        if (real.getMonthValue() == 12 && real.getDayOfMonth() >= 24 && real.getDayOfMonth() <= 26) {
            return true;
        }
        Snapshot snap = current;
        return snap != null
                && snap.months().size() == 12
                && snap.monthIndex() == 12
                && snap.dayOfMonth() >= 24
                && snap.dayOfMonth() <= 26;
    }
}
