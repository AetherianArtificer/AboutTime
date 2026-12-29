package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.api.impl.v1.AboutTimeEvents;
import com.aetherianartificer.abouttime.api.v1.event.CalendarChangedEvent;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;

public final class AboutTimeCalendar {
    private AboutTimeCalendar() {}

    public static CalendarDate today(MinecraftServer server) {
        return dateOf(server, worldDay(server));
    }

    public static CalendarDate dateOf(MinecraftServer server, long worldDay) {
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        CalendarProfile profile = activeProfile(server);
        if (profile == null) return CalendarDate.UNKNOWN;
        CalendarType type = CalendarTypes.resolveDriverFor(profile.id());
        if (type == null) return CalendarDate.UNKNOWN;
        return type.compute(server, profile, worldDay, data.epochYearOffset());
    }

    public static long worldDay(MinecraftServer server) {
        return WorldCalendarSavedData.get(server).worldDayCounter();
    }

    public static int epochYearOffset(MinecraftServer server) {
        return WorldCalendarSavedData.get(server).epochYearOffset();
    }

    /** Weekday of world day 0. Worlds imported from Townstead start their weeks on world day 0, as Townstead did. */
    public static int weekdayOffset(@Nullable MinecraftServer server, CalendarProfile profile, int epochYearOffset) {
        if (server != null && WorldCalendarSavedData.get(server).townsteadLayout()) return 0;
        return LeapEngine.weekdayOffset(profile, epochYearOffset);
    }

    public static long lifeEpochShift(MinecraftServer server) {
        return WorldCalendarSavedData.get(server).lifeEpochShift();
    }

    // Biological/simulation day counter: excludes admin date-relabeling shifts so editing the date never ages mobs.
    public static long lifeDay(MinecraftServer server) {
        return WorldCalendarSavedData.get(server).lifeDay();
    }

    public static long lifeTicks(MinecraftServer server) {
        return WorldCalendarSavedData.get(server).lifeTicks(server.overworld().getDayTime());
    }

    public static long worldDayForDate(MinecraftServer server, int displayYear, int month, int day) {
        CalendarProfile profile = activeProfile(server);
        if (profile == null) return worldDay(server);
        List<MonthDef> months = profile.months();
        List<LeapRule> rules = profile.leapRules();
        LeapEngine.YearLayout layout = LeapEngine.layoutForYear(months, rules, displayYear);
        int monthCount = Math.max(1, layout.months().size());
        int m = Math.max(1, Math.min(month, monthCount));
        int maxDay = Math.max(1, layout.months().get(m - 1).days());
        int d = Math.max(1, Math.min(day, maxDay));
        return LeapEngine.worldDayAtYearStart(months, rules, displayYear, epochYearOffset(server))
                + LeapEngine.daysBeforeMonth(months, rules, displayYear, m)
                + (d - 1) - CalendarStretch.shift(server, profile);
    }

    public static void setEpochYearOffset(MinecraftServer server, int offset) {
        WorldCalendarSavedData.get(server).setEpochYearOffset(offset);
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.EPOCH);
    }

    public static void rebaseToDisplayYear(MinecraftServer server, int displayYear) {
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        CalendarProfile profile = activeProfile(server);
        if (profile == null) return;
        CalendarType type = CalendarTypes.resolveDriverFor(profile.id());
        if (type == null) return;
        CalendarDate now = type.compute(server, profile, data.worldDayCounter(), 0);
        data.setEpochYearOffset(displayYear - now.year());
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.EPOCH);
    }

    public static void setWorldDay(MinecraftServer server, long worldDay) {
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        data.relabelWorldDay(worldDay);
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.DATE_RELABELED);
    }

    @Nullable
    public static CalendarDate setToDate(MinecraftServer server, int displayYear, int month, int day) {
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        CalendarProfile profile = activeProfile(server);
        if (profile == null) return null;
        CalendarType type = CalendarTypes.resolveDriverFor(profile.id());
        if (type == null) return null;

        List<MonthDef> months = profile.months();
        List<LeapRule> rules = profile.leapRules();
        LeapEngine.YearLayout layout = LeapEngine.layoutForYear(months, rules, displayYear);
        if (month < 1 || month > layout.months().size()) return null;
        if (day < 1 || day > layout.months().get(month - 1).days()) return null;

        long counter = data.worldDayCounter();
        int newOffset = displayYear - type.compute(server, profile, counter, 0).year();
        int curDayOfYear = type.compute(server, profile, counter, newOffset).dayOfYear();
        int targetDayOfYear = LeapEngine.daysBeforeMonth(months, rules, displayYear, month) + day;
        long newCounter = counter + (targetDayOfYear - curDayOfYear);

        data.setEpochYearOffset(newOffset);
        data.relabelWorldDay(newCounter);
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.DATE_RELABELED);
        return type.compute(server, profile, newCounter, newOffset);
    }

    public static CalendarDate matchToday(MinecraftServer server) {
        LocalDate now = LocalDate.now();
        CalendarDate literal = setToDate(server, now.getYear(), now.getMonthValue(), now.getDayOfMonth());
        if (literal != null) return literal;

        CalendarProfile profile = activeProfile(server);
        if (profile == null) return CalendarDate.UNKNOWN;
        LeapEngine.YearLayout layout = LeapEngine.layoutForYear(profile.months(), profile.leapRules(), now.getYear());
        int doy = Math.min(now.getDayOfYear(), Math.max(1, layout.daysPerYear()));
        int month = 1, day = 1, acc = 0;
        List<MonthDef> ms = layout.months();
        for (int i = 0; i < ms.size(); i++) {
            int d = ms.get(i).days();
            if (doy <= acc + d) { month = i + 1; day = doy - acc; break; }
            acc += d;
        }
        CalendarDate positional = setToDate(server, now.getYear(), month, day);
        return positional != null ? positional : CalendarDate.UNKNOWN;
    }

    public static String activeTimeMode(MinecraftServer server) {
        if (server != null) {
            String override = WorldCalendarSavedData.get(server).timeModeOverride();
            if (override != null) return override;
        }
        return AboutTimeSettings.calendarTimeMode();
    }

    public static boolean isRealClockMode(MinecraftServer server) {
        return "real_clock".equals(activeTimeMode(server));
    }

    public static void setTimeModeOverride(MinecraftServer server, @Nullable String mode) {
        WorldCalendarSavedData.get(server).setTimeModeOverride(mode);
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.TIME_MODE);
    }

    public static void setProfileOverride(MinecraftServer server, @Nullable ResourceLocation id) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        WorldCalendarSavedData.get(server).setActiveProfileOverride(canon);
        onCalendarChanged(server, CalendarChangedEvent.ChangeKind.PROFILE);
    }

    private static void onCalendarChanged(MinecraftServer server, CalendarChangedEvent.ChangeKind kind) {
        if (kind == CalendarChangedEvent.ChangeKind.DATE_RELABELED || kind == CalendarChangedEvent.ChangeKind.EPOCH) {
            WorldCalendarSavedData.get(server).cancelLegacyImport();
        }
        AboutTime.broadcastCalendarSync(server);
        AboutTime.broadcastMarkersSync(server);
        AboutTimeEvents.fireCalendarChanged(server, kind);
    }

    @Nullable
    public static CalendarProfile activeProfile(MinecraftServer server) {
        return CalendarStretch.apply(server, chosenProfile(server));
    }

    @Nullable
    private static CalendarProfile chosenProfile(MinecraftServer server) {
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        ResourceLocation override = data.activeProfileOverride();
        if (override != null) {
            CalendarProfile p = resolveProfileById(override, data.townsteadLayout());
            if (p != null) return p;
        }
        String configChoice = AboutTimeSettings.calendarProfile();
        if (configChoice != null && !configChoice.isBlank() && !configChoice.equalsIgnoreCase("auto")) {
            ResourceLocation parsed = DataPackLang.parseId(configChoice);
            if (parsed != null) {
                CalendarProfile p = resolveProfileById(parsed, data.townsteadLayout());
                if (p != null) return p;
            }
        }
        ResourceLocation autoId = CalendarCompat.resolveAutoId();
        CalendarProfile resolved = resolveProfileById(autoId, data.townsteadLayout());
        if (resolved != null) return resolved;
        return CalendarProfileRegistry.byId(CalendarCompat.vanillaId());
    }

    @Nullable
    public static CalendarProfile resolveProfileById(ResourceLocation id) {
        return resolveProfileById(id, false);
    }

    @Nullable
    private static CalendarProfile resolveProfileById(ResourceLocation id, boolean townsteadLayout) {
        if (id == null) return null;
        CalendarProfile dynamic = DynamicProfileSources.tryBuild(id, townsteadLayout).orElse(null);
        if (dynamic != null) return dynamic;
        CalendarProfile direct = CalendarProfileRegistry.byId(id);
        if (direct != null) return direct;
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (canon != null && !canon.equals(id)) {
            dynamic = DynamicProfileSources.tryBuild(canon, townsteadLayout).orElse(null);
            if (dynamic != null) return dynamic;
            return CalendarProfileRegistry.byId(canon);
        }
        return null;
    }
}
