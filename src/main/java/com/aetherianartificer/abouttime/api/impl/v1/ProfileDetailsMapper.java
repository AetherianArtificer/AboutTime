package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileDetails;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarStretch;
import com.aetherianartificer.abouttime.calendar.Era;
import com.aetherianartificer.abouttime.calendar.LeapRule;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Copies an internal calendar profile into the public API's records. */
public final class ProfileDetailsMapper {
    private ProfileDetailsMapper() {}

    public static CalendarProfileDetails map(CalendarProfile p) {
        List<CalendarProfileDetails.Weekday> weekdays = p.weekdays() == null ? List.of() : p.weekdays().stream()
                .map(w -> new CalendarProfileDetails.Weekday(w.longName(), w.shortName())).toList();
        List<CalendarProfileDetails.Era> eras = p.eras() == null ? List.of() : p.eras().stream()
                .map(e -> new CalendarProfileDetails.Era(e.name(), e.startYear(), e.firstYearDisplayedAs(),
                        e.direction() == Era.Direction.DESCENDING)).toList();
        Map<String, Component> formats = new LinkedHashMap<>();
        if (p.formats() != null) p.formats().forEach((style, text) -> formats.put(style.jsonKey, text));
        List<CalendarProfileDetails.LeapRule> rules = p.leapRules() == null ? List.of() : p.leapRules().stream()
                .map(r -> new CalendarProfileDetails.LeapRule(match(r.when()), change(r.action()))).toList();
        return new CalendarProfileDetails(p.id().toString(), p.displayName(), p.daysPerWeek(),
                CalendarStretch.isStretched(p), months(p.months()), weekdays,
                p.yearSuffix() == null ? Component.empty() : p.yearSuffix(), eras, Map.copyOf(formats), rules);
    }

    public static List<CalendarProfileDetails.Month> months(List<MonthDef> months) {
        return months.stream().map(m -> new CalendarProfileDetails.Month(m.commonName(), m.days())).toList();
    }

    private static CalendarProfileDetails.YearMatch match(LeapRule.Predicate when) {
        if (when instanceof LeapRule.Equals e) return remainder(e.mod(), List.of(Math.floorMod(e.equalsValue(), e.mod())));
        if (when instanceof LeapRule.In in) {
            List<Integer> remainders = new ArrayList<>(in.residues().length);
            for (int r : in.residues()) remainders.add(Math.floorMod(r, in.mod()));
            return remainder(in.mod(), List.copyOf(remainders));
        }
        if (when instanceof LeapRule.AllOf all) return group(CalendarProfileDetails.MatchType.ALL, all.parts());
        if (when instanceof LeapRule.AnyOf any) return group(CalendarProfileDetails.MatchType.ANY, any.parts());
        throw new IllegalStateException("Unknown predicate type: " + when.getClass());
    }

    private static CalendarProfileDetails.YearMatch remainder(int modulus, List<Integer> remainders) {
        return new CalendarProfileDetails.YearMatch(CalendarProfileDetails.MatchType.REMAINDER, modulus, remainders, List.of());
    }

    private static CalendarProfileDetails.YearMatch group(CalendarProfileDetails.MatchType type, List<LeapRule.Predicate> parts) {
        return new CalendarProfileDetails.YearMatch(type, 0, List.of(),
                parts.stream().map(ProfileDetailsMapper::match).toList());
    }

    private static CalendarProfileDetails.MonthChange change(LeapRule.Action action) {
        if (action instanceof LeapRule.AdjustDays a) {
            return new CalendarProfileDetails.MonthChange(CalendarProfileDetails.ChangeType.ADJUST_DAYS,
                    a.monthIndex(), a.delta(), Component.empty());
        }
        if (action instanceof LeapRule.InsertMonth i) {
            return new CalendarProfileDetails.MonthChange(CalendarProfileDetails.ChangeType.INSERT_MONTH,
                    i.afterMonthIndex() == null ? -1 : i.afterMonthIndex(), i.month().days(), i.month().commonName());
        }
        if (action instanceof LeapRule.RenameMonth r) {
            return new CalendarProfileDetails.MonthChange(CalendarProfileDetails.ChangeType.RENAME_MONTH,
                    r.monthIndex(), 0, r.newName());
        }
        throw new IllegalStateException("Unknown action type: " + action.getClass());
    }
}
