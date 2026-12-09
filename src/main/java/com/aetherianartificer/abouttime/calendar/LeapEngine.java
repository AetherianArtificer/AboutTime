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

    private static final int MAX_PRECOMPUTED_CYCLE = 2048;

    private static final ConcurrentMap<CacheKey, RulePlan> PLANS = new ConcurrentHashMap<>();
    private static volatile @Nullable RulePlan lastPlan;

    private static volatile @Nullable CalendarProfile lastWeekdayProfile;
    private static volatile int lastWeekdayEpoch;
    private static volatile int lastWeekdayOffset;

    private static volatile @Nullable CalendarProfile lastGregorianProfile;
    private static volatile boolean lastGregorianResult;

    private static final int[] GREGORIAN_MONTH_DAYS = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};

    private LeapEngine() {}

    /**
     * Weekday index (0 = Monday .. 6 = Sunday) of {@code worldDay == 0} (January 1 of {@code epochYearOffset}).
     * For unstretched proleptic Gregorian profiles, aligns {@code worldDay == 0} to the true real-world day of week
     * of January 1 in {@code epochYearOffset} so every date across past, present, and future years matches real
     * Gregorian weekdays. Non-Gregorian and season-stretched profiles remain anchored at 0.
     */
    public static int weekdayOffset(@Nullable CalendarProfile profile, int epochYearOffset) {
        if (profile == null) return 0;
        if (lastWeekdayProfile == profile && lastWeekdayEpoch == epochYearOffset) {
            return lastWeekdayOffset;
        }
        int result = 0;
        if (isGregorianLayout(profile)) {
            int clampedYear = Math.max(-999_999_999, Math.min(999_999_999, epochYearOffset));
            result = LocalDate.of(clampedYear, 1, 1).getDayOfWeek().getValue() - 1;
        }
        lastWeekdayOffset = result;
        lastWeekdayEpoch = epochYearOffset;
        lastWeekdayProfile = profile;
        return result;
    }

    public static boolean isGregorianLayout(@Nullable CalendarProfile profile) {
        if (profile == null) return false;
        if (lastGregorianProfile == profile) return lastGregorianResult;
        boolean res = computeIsGregorianLayout(profile);
        lastGregorianResult = res;
        lastGregorianProfile = profile;
        return res;
    }

    private static boolean computeIsGregorianLayout(CalendarProfile profile) {
        if (profile.daysPerWeek() != 7 || CalendarStretch.isStretched(profile)) return false;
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

    private static RulePlan planFor(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules) {
        List<LeapRule> normRules = (leapRules == null || leapRules.isEmpty()) ? null : leapRules;
        RulePlan recent = lastPlan;
        if (recent != null && recent.baseMonths == baseMonths && recent.leapRules == normRules) {
            return recent;
        }
        CacheKey key = new CacheKey(baseMonths, normRules);
        RulePlan plan = PLANS.get(key);
        if (plan == null) {
            RulePlan fresh = new RulePlan(baseMonths, normRules);
            RulePlan prior = PLANS.putIfAbsent(key, fresh);
            plan = prior != null ? prior : fresh;
        }
        lastPlan = plan;
        return plan;
    }

    public static YearLayout layoutForYear(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year) {
        return planFor(baseMonths, leapRules).layoutForYear(year);
    }

    public static int daysInYear(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year) {
        return planFor(baseMonths, leapRules).daysInYear(year);
    }

    public static int daysInMonth(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year, int monthIndex) {
        List<MonthDef> ms = planFor(baseMonths, leapRules).layoutForYear(year).months();
        if (monthIndex < 1 || monthIndex > ms.size()) return 0;
        return ms.get(monthIndex - 1).days();
    }

    public static Split splitWorldDay(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules,
                                      long worldDay, int epochYearOffset) {
        return planFor(baseMonths, leapRules).splitWorldDay(worldDay, epochYearOffset);
    }

    public static Split splitWorldDay(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, long worldDay) {
        return splitWorldDay(baseMonths, leapRules, worldDay, 0);
    }

    public static int daysBeforeMonth(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules, int year, int monthIndex) {
        return planFor(baseMonths, leapRules).daysBeforeMonth(year, monthIndex);
    }

    public static long worldDayAtYearStart(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules,
                                           int displayYear, int epochYearOffset) {
        return planFor(baseMonths, leapRules).worldDayAtYearStart(displayYear, epochYearOffset);
    }

    private static YearLayout compute(List<MonthDef> baseMonths, List<LeapRule> leapRules, int year) {
        List<MonthDef> working = new ArrayList<>(baseMonths);
        List<PendingInsert> inserts = null;
        for (int r = 0, rn = leapRules.size(); r < rn; r++) {
            LeapRule rule = leapRules.get(r);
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
                if (inserts == null) inserts = new ArrayList<>(2);
                inserts.add(new PendingInsert(ins.afterMonthIndex(), ins.month()));
            }
        }
        if (inserts != null && !inserts.isEmpty()) {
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

    private static int[] buildMonthPrefixes(List<MonthDef> months) {
        int n = months.size();
        int[] pref = new int[n + 1];
        int acc = 0;
        for (int i = 0; i < n; i++) {
            acc += months.get(i).days();
            pref[i + 1] = acc;
        }
        return pref;
    }

    private static Split splitWithinYear(int[] monthPrefixes, int year, int dayInYear) {
        int n = monthPrefixes.length - 1;
        if (n <= 0) return new Split(year, 1, 1, 1);
        for (int i = 0; i < n; i++) {
            if (dayInYear < monthPrefixes[i + 1]) {
                return new Split(year, i + 1, dayInYear - monthPrefixes[i] + 1, dayInYear + 1);
            }
        }
        int lastDays = monthPrefixes[n] - monthPrefixes[n - 1];
        return new Split(year, n, Math.max(1, lastDays), monthPrefixes[n]);
    }

    private static Split splitWithinYear(List<MonthDef> months, int year, int dayInYear) {
        int acc = 0;
        for (int i = 0, n = months.size(); i < n; i++) {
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
        for (int i = 0, n = months.size(); i < n; i++) total += months.get(i).days();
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
        PLANS.clear();
        lastPlan = null;
        lastWeekdayProfile = null;
        lastGregorianProfile = null;
    }

    /**
     * Precomputed immutable calendar-year table for a (baseMonths, leapRules) pair.
     * For cyclic calendars (Gregorian 400y, Julian 4y, Hebrew 19y, Islamic 30y, Persian 33y, etc.),
     * precomputes the full cycle layouts and cumulative day prefixes once so {@code daysInYear},
     * {@code layoutForYear}, {@code daysBeforeMonth}, and {@code worldDayAtYearStart} run in O(1),
     * and {@code splitWorldDay} runs in O(log(cyclePeriod)) binary search with zero allocations.
     */
    private static final class RulePlan {
        final List<MonthDef> baseMonths;
        @Nullable final List<LeapRule> leapRules;
        final YearLayout staticLayout;
        final int[] staticMonthPrefixes;
        final int cyclePeriod;
        final long daysPerCycle;
        @Nullable final YearLayout[] cycleLayouts;
        @Nullable final int[][] cycleMonthPrefixes;
        @Nullable final int[] cyclePrefixDays;
        @Nullable final ConcurrentMap<Integer, YearLayout> dynamicYears;

        RulePlan(List<MonthDef> baseMonths, @Nullable List<LeapRule> leapRules) {
            this.baseMonths = baseMonths;
            this.leapRules = leapRules;
            int baseDpy = sumDays(baseMonths);
            this.staticLayout = new YearLayout(baseMonths, baseDpy);
            this.staticMonthPrefixes = buildMonthPrefixes(baseMonths);

            if (leapRules == null) {
                this.cyclePeriod = 0;
                this.daysPerCycle = baseDpy;
                this.cycleLayouts = null;
                this.cycleMonthPrefixes = null;
                this.cyclePrefixDays = null;
                this.dynamicYears = null;
                return;
            }

            int detected = detectCyclePeriod(leapRules);
            if (detected > 0 && detected <= MAX_PRECOMPUTED_CYCLE) {
                YearLayout[] layouts = new YearLayout[detected];
                int[][] monthPrefs = new int[detected][];
                int[] prefDays = new int[detected + 1];
                long acc = 0L;
                boolean valid = true;
                for (int i = 0; i < detected; i++) {
                    YearLayout yl = compute(baseMonths, leapRules, i);
                    layouts[i] = yl;
                    monthPrefs[i] = buildMonthPrefixes(yl.months());
                    acc += yl.daysPerYear();
                    if (acc > Integer.MAX_VALUE) {
                        valid = false;
                        break;
                    }
                    prefDays[i + 1] = (int) acc;
                }
                if (valid && acc > 0L) {
                    this.cyclePeriod = detected;
                    this.daysPerCycle = acc;
                    this.cycleLayouts = layouts;
                    this.cycleMonthPrefixes = monthPrefs;
                    this.cyclePrefixDays = prefDays;
                    this.dynamicYears = null;
                    return;
                }
            }

            this.cyclePeriod = detected;
            this.cycleLayouts = null;
            this.cycleMonthPrefixes = null;
            this.cyclePrefixDays = null;
            this.dynamicYears = new ConcurrentHashMap<>();
            long cycDays = 0L;
            if (detected > 0) {
                for (int y = 0; y < detected; y++) {
                    cycDays += dynamicLayoutForYear(y).daysPerYear();
                }
            }
            this.daysPerCycle = cycDays;
        }

        YearLayout layoutForYear(int year) {
            if (leapRules == null) return staticLayout;
            if (cycleLayouts != null) {
                return cycleLayouts[Math.floorMod(year, cyclePeriod)];
            }
            return dynamicLayoutForYear(year);
        }

        int daysInYear(int year) {
            if (leapRules == null) return staticLayout.daysPerYear();
            if (cycleLayouts != null) {
                return cycleLayouts[Math.floorMod(year, cyclePeriod)].daysPerYear();
            }
            return dynamicLayoutForYear(year).daysPerYear();
        }

        int daysBeforeMonth(int year, int monthIndex) {
            if (monthIndex <= 1) return 0;
            if (leapRules == null) {
                int idx = Math.min(monthIndex - 1, staticMonthPrefixes.length - 1);
                return staticMonthPrefixes[idx];
            }
            if (cycleMonthPrefixes != null) {
                int[] pref = cycleMonthPrefixes[Math.floorMod(year, cyclePeriod)];
                int idx = Math.min(monthIndex - 1, pref.length - 1);
                return pref[idx];
            }
            List<MonthDef> ms = dynamicLayoutForYear(year).months();
            int upTo = Math.min(monthIndex - 1, ms.size());
            int acc = 0;
            for (int i = 0; i < upTo; i++) acc += ms.get(i).days();
            return acc;
        }

        long worldDayAtYearStart(int displayYear, int epochYearOffset) {
            if (leapRules == null) {
                return (long) (displayYear - epochYearOffset) * (long) staticLayout.daysPerYear();
            }
            if (cyclePrefixDays != null) {
                return absDayAtYearStart(displayYear) - absDayAtYearStart(epochYearOffset);
            }
            long total = 0L;
            int y = epochYearOffset;
            if (cyclePeriod > 0 && daysPerCycle > 0L) {
                int diff = displayYear - epochYearOffset;
                long fullCycles = diff / cyclePeriod;
                total += fullCycles * daysPerCycle;
                y += (int) (fullCycles * cyclePeriod);
            }
            if (displayYear >= y) {
                for (; y < displayYear; y++) total += daysInYear(y);
            } else {
                for (int k = displayYear; k < y; k++) total -= daysInYear(k);
            }
            return total;
        }

        Split splitWorldDay(long worldDay, int epochYearOffset) {
            if (leapRules == null) {
                int dpy = staticLayout.daysPerYear();
                if (dpy <= 0) return new Split(epochYearOffset, 1, 1, 1);
                long yearsElapsed = Math.floorDiv(worldDay, (long) dpy);
                int dayInYear = (int) Math.floorMod(worldDay, (long) dpy);
                int displayYear = (int) (yearsElapsed + epochYearOffset);
                return splitWithinYear(staticMonthPrefixes, displayYear, dayInYear);
            }
            if (cyclePrefixDays != null && cycleMonthPrefixes != null) {
                long absTarget = absDayAtYearStart(epochYearOffset) + worldDay;
                long cycleIdx = Math.floorDiv(absTarget, daysPerCycle);
                int rem = (int) Math.floorMod(absTarget, daysPerCycle);

                // Binary search cyclePrefixDays[0..cyclePeriod] for largest lo with cyclePrefixDays[lo] <= rem
                int lo = 0;
                int hi = cyclePeriod - 1;
                while (lo < hi) {
                    int mid = (lo + hi + 1) >>> 1;
                    if (cyclePrefixDays[mid] <= rem) lo = mid;
                    else hi = mid - 1;
                }
                int displayYear = (int) (cycleIdx * cyclePeriod + lo);
                int dayInYear = rem - cyclePrefixDays[lo];
                return splitWithinYear(cycleMonthPrefixes[lo], displayYear, dayInYear);
            }

            long remaining = worldDay;
            int displayYear = epochYearOffset;
            if (daysPerCycle > 0L && cyclePeriod > 0) {
                long fullCycles = Math.floorDiv(remaining, daysPerCycle);
                displayYear = (int) (fullCycles * cyclePeriod + epochYearOffset);
                remaining -= fullCycles * daysPerCycle;
            }
            while (true) {
                int dpy = daysInYear(displayYear);
                if (dpy <= 0) return new Split(displayYear, 1, 1, 1);
                if (remaining < 0L) {
                    displayYear--;
                    remaining += daysInYear(displayYear);
                    continue;
                }
                if (remaining < dpy) {
                    return splitWithinYear(dynamicLayoutForYear(displayYear).months(), displayYear, (int) remaining);
                }
                remaining -= dpy;
                displayYear++;
            }
        }

        private long absDayAtYearStart(int year) {
            long cyc = Math.floorDiv((long) year, (long) cyclePeriod);
            int rem = Math.floorMod(year, cyclePeriod);
            return cyc * daysPerCycle + cyclePrefixDays[rem];
        }

        private YearLayout dynamicLayoutForYear(int year) {
            YearLayout cached = dynamicYears.get(year);
            if (cached != null) return cached;
            YearLayout fresh = compute(baseMonths, leapRules, year);
            YearLayout prior = dynamicYears.putIfAbsent(year, fresh);
            return prior != null ? prior : fresh;
        }
    }

    private record CacheKey(List<MonthDef> months, @Nullable List<LeapRule> rules) {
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
