package com.aetherianartificer.abouttime.calendar;

import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class LeapEngine {

    public record YearLayout(List<MonthDef> months, int daysPerYear) {
        public YearLayout {
            months = List.copyOf(months);
            if (daysPerYear < 0) throw new IllegalArgumentException("daysPerYear must be >= 0");
        }
    }

    private static final ConcurrentMap<CacheKey, ConcurrentMap<Integer, YearLayout>> CACHE = new ConcurrentHashMap<>();

    private static final int[] GREGORIAN_MONTH_DAYS = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};

    private LeapEngine() {}

    /**
     * Weekday index (0 = Monday .. 6 = Sunday) of {@code worldDay == 0} (January 1 of {@code epochYearOffset}).
     * For unstretched proleptic Gregorian profiles, aligns {@code worldDay == 0} to the true real-world day of week
     * of January 1 in {@code epochYearOffset} so every date across past, present, and future years matches real
     * Gregorian weekdays. Non-Gregorian and season-stretched profiles remain anchored at 0.
     */
    public static int weekdayOffset(@Nullable CalendarProfile profile, int epochYearOffset) {
        if (!isGregorianLayout(profile)) return 0;
        int clampedYear = Math.max(-999_999_999, Math.min(999_999_999, epochYearOffset));
        return LocalDate.of(clampedYear, 1, 1).getDayOfWeek().getValue() - 1;
    }

    public static boolean isGregorianLayout(@Nullable CalendarProfile profile) {
        if (profile == null || profile.daysPerWeek() != 7 || CalendarStretch.isStretched(profile)) return false;
        List<MonthDef> base = profile.months();
        if (base.size() != GREGORIAN_MONTH_DAYS.length) return false;
        for (int i = 0; i < GREGORIAN_MONTH_DAYS.length; i++) {
            if (base.get(i).days() != GREGORIAN_MONTH_DAYS[i]) return false;
        }
        List<LeapRule> rules = profile.leapRules();
        if (rules == null || rules.isEmpty()) return false;
        return daysInYear(base, rules, 2000) == 366
                && daysInYear(base, rules, 1900) == 365
                && daysInYear(base, rules, 2024) == 366
                && daysInYear(base, rules, 2026) == 365;
    }

    public static YearLayout layoutForYear(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year) {
        if (leapRules == null || leapRules.isEmpty()) {
            return new YearLayout(baseMonths, sumDays(baseMonths));
        }
        CacheKey key = new CacheKey(baseMonths, leapRules);
        ConcurrentMap<Integer, YearLayout> yearMap = CACHE.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        YearLayout cached = yearMap.get(year);
        if (cached != null) return cached;
        YearLayout fresh = compute(baseMonths, leapRules, year);
        YearLayout prior = yearMap.putIfAbsent(year, fresh);
        return prior != null ? prior : fresh;
    }

    public static int daysInYear(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year) {
        return layoutForYear(baseMonths, leapRules, year).daysPerYear();
    }

    public static int daysInMonth(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year, int monthIndex) {
        List<MonthDef> ms = layoutForYear(baseMonths, leapRules, year).months();
        if (monthIndex < 1 || monthIndex > ms.size()) return 0;
        return ms.get(monthIndex - 1).days();
    }

    public static Split splitWorldDay(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules,
                                      long worldDay, int epochYearOffset) {
        if (leapRules == null || leapRules.isEmpty()) {
            int dpy = sumDays(baseMonths);
            if (dpy <= 0) return new Split(epochYearOffset, 1, 1, 1);
            long yearsElapsed = Math.floorDiv(worldDay, (long) dpy);
            int dayInYear = (int) Math.floorMod(worldDay, (long) dpy);
            int displayYear = (int) (yearsElapsed + epochYearOffset);
            return splitWithinYear(baseMonths, displayYear, dayInYear);
        }
        int cyclePeriod = detectCyclePeriod(leapRules);
        long daysPerCycle = 0L;
        if (cyclePeriod > 0) {
            for (int y = 0; y < cyclePeriod; y++) {
                daysPerCycle += daysInYear(baseMonths, leapRules, epochYearOffset + y);
            }
        }
        long remaining = worldDay;
        int displayYear = epochYearOffset;
        if (daysPerCycle > 0 && cyclePeriod > 0) {
            long fullCycles = Math.floorDiv(remaining, daysPerCycle);
            displayYear = (int) (fullCycles * cyclePeriod + epochYearOffset);
            remaining -= fullCycles * daysPerCycle;
        }
        while (true) {
            int dpy = daysInYear(baseMonths, leapRules, displayYear);
            if (dpy <= 0) {
                return new Split(displayYear, 1, 1, 1);
            }
            if (remaining < 0L) {
                displayYear--;
                int prevDpy = daysInYear(baseMonths, leapRules, displayYear);
                remaining += prevDpy;
                continue;
            }
            if (remaining < dpy) {
                return splitWithinYear(layoutForYear(baseMonths, leapRules, displayYear).months(),
                        displayYear, (int) remaining);
            }
            remaining -= dpy;
            displayYear++;
        }
    }

    public static Split splitWorldDay(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, long worldDay) {
        return splitWorldDay(baseMonths, leapRules, worldDay, 0);
    }

    public static int daysBeforeMonth(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year, int monthIndex) {
        List<MonthDef> ms = layoutForYear(baseMonths, leapRules, year).months();
        int upTo = Math.min(monthIndex - 1, ms.size());
        int acc = 0;
        for (int i = 0; i < upTo; i++) acc += ms.get(i).days();
        return acc;
    }

    public static long worldDayAtYearStart(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules,
                                           int displayYear, int epochYearOffset) {
        if (leapRules == null || leapRules.isEmpty()) {
            return (long) (displayYear - epochYearOffset) * (long) sumDays(baseMonths);
        }
        long total = 0L;
        if (displayYear >= epochYearOffset) {
            for (int y = epochYearOffset; y < displayYear; y++) total += daysInYear(baseMonths, leapRules, y);
        } else {
            for (int y = displayYear; y < epochYearOffset; y++) total -= daysInYear(baseMonths, leapRules, y);
        }
        return total;
    }

    private static YearLayout compute(List<MonthDef> baseMonths, List<LeapRule> leapRules, int year) {
        List<MonthDef> working = new ArrayList<>(baseMonths);
        List<PendingInsert> inserts = new ArrayList<>(0);
        for (LeapRule rule : leapRules) {
            if (!rule.when().test(year)) continue;
            LeapRule.Action a = rule.action();
            if (a instanceof LeapRule.AdjustDays adj) {
                int idx = adj.monthIndex() - 1;
                if (idx < 0 || idx >= working.size()) continue;
                MonthDef cur = working.get(idx);
                int newDays = cur.days() + adj.delta();
                if (newDays <= 0) continue; // refuse to zero/negative a month
                working.set(idx, new MonthDef(cur.commonName(), newDays));
            } else if (a instanceof LeapRule.RenameMonth ren) {
                int idx = ren.monthIndex() - 1;
                if (idx < 0 || idx >= working.size()) continue;
                MonthDef cur = working.get(idx);
                working.set(idx, new MonthDef(ren.newName(), cur.days()));
            } else if (a instanceof LeapRule.InsertMonth ins) {
                inserts.add(new PendingInsert(ins.afterMonthIndex(), ins.month()));
            }
        }
        if (!inserts.isEmpty()) {
            inserts.sort((x, y) -> {
                int xi = x.afterMonthIndex == null ? Integer.MIN_VALUE : x.afterMonthIndex;
                int yi = y.afterMonthIndex == null ? Integer.MIN_VALUE : y.afterMonthIndex;
                return Integer.compare(yi, xi);
            });
            for (PendingInsert ins : inserts) {
                if (ins.afterMonthIndex == null) {
                    working.add(ins.month);
                } else {
                    int pos = Math.min(working.size(), Math.max(0, ins.afterMonthIndex));
                    working.add(pos, ins.month);
                }
            }
        }
        return new YearLayout(working, sumDays(working));
    }

    private static Split splitWithinYear(List<MonthDef> months, int year, int dayInYear) {
        int acc = 0;
        for (int i = 0; i < months.size(); i++) {
            int d = months.get(i).days();
            if (dayInYear < acc + d) {
                return new Split(year, i + 1, dayInYear - acc + 1, dayInYear + 1);
            }
            acc += d;
        }
        int lastIdx = Math.max(1, months.size());
        int lastDays = months.isEmpty() ? 1 : months.get(months.size() - 1).days();
        return new Split(year, lastIdx, lastDays, acc);
    }

    private static int sumDays(List<MonthDef> months) {
        int total = 0;
        for (MonthDef m : months) total += m.days();
        return total;
    }

    private static int detectCyclePeriod(List<LeapRule> rules) {
        long lcm = 1L;
        boolean any = false;
        for (LeapRule rule : rules) {
            long sub = predicateMod(rule.when());
            if (sub > 0L) {
                lcm = lcm(lcm, sub);
                any = true;
                if (lcm > 100_000L) return 0; // bail on absurd cycles
            }
        }
        return any ? (int) lcm : 0;
    }

    private static long predicateMod(LeapRule.Predicate p) {
        if (p instanceof LeapRule.Equals e) return e.mod();
        if (p instanceof LeapRule.In i) return i.mod();
        if (p instanceof LeapRule.AllOf a) {
            long lcm = 1L;
            for (LeapRule.Predicate part : a.parts()) {
                long sub = predicateMod(part);
                if (sub > 0L) lcm = lcm(lcm, sub);
            }
            return lcm;
        }
        if (p instanceof LeapRule.AnyOf a) {
            long lcm = 1L;
            for (LeapRule.Predicate part : a.parts()) {
                long sub = predicateMod(part);
                if (sub > 0L) lcm = lcm(lcm, sub);
            }
            return lcm;
        }
        return 0L;
    }

    private static long lcm(long a, long b) {
        if (a == 0 || b == 0) return 0;
        return Math.abs(a / gcd(a, b) * b);
    }

    private static long gcd(long a, long b) {
        a = Math.abs(a); b = Math.abs(b);
        while (b != 0) { long t = a % b; a = b; b = t; }
        return a;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private record CacheKey(List<MonthDef> months, List<LeapRule> rules) {
        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CacheKey ck)) return false;
            return ck.months == months && ck.rules == rules;
        }
        @Override
        public int hashCode() {
            return System.identityHashCode(months) * 31 + System.identityHashCode(rules);
        }
    }

    private record PendingInsert(@Nullable Integer afterMonthIndex, MonthDef month) {}

    public record Split(int year, int monthIndex, int dayOfMonth, int dayOfYear) {}

    public static final YearLayout EMPTY = new YearLayout(Collections.emptyList(), 0);
}
