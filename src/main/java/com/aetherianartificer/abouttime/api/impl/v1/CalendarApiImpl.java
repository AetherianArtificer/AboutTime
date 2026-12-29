package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.CalendarApi;
import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileDetails;
import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileSnapshot;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarProfileChoices;
import com.aetherianartificer.abouttime.calendar.CalendarStretch;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class CalendarApiImpl implements CalendarApi {

    static CalendarSnapshot snapshot(MinecraftServer server, long worldDay) {
        if (server == null) return CalendarSnapshot.UNKNOWN;
        CalendarDate date = AboutTimeCalendar.dateOf(server, worldDay);
        if (date == null || date == CalendarDate.UNKNOWN) return CalendarSnapshot.UNKNOWN;
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        String monthName = "", weekdayName = "", profileId = "";
        int monthDays = 0;
        boolean intercalary = false;
        if (profile != null) {
            profileId = profile.id().toString();
            List<MonthDef> yearMonths = profile.monthsForYear(date.year());
            if (date.monthIndex() >= 1 && date.monthIndex() <= yearMonths.size()) {
                MonthDef m = yearMonths.get(date.monthIndex() - 1);
                monthName = m.commonName().getString();
                monthDays = m.days();
                intercalary = m.days() == 1;
            }
            if (profile.weekdays() != null && date.dayOfWeek() >= 0 && date.dayOfWeek() < profile.weekdays().size()) {
                weekdayName = profile.weekdays().get(date.dayOfWeek()).longName().getString();
            }
        }
        String season = date.season() == null ? "" : date.season().name().toLowerCase(Locale.ROOT);
        long lifeDay = worldDay - AboutTimeCalendar.lifeEpochShift(server);
        Component formatted = CalendarDateFormatter.format(server, worldDay, CalendarDateFormatter.Style.MEDIUM);
        return new CalendarSnapshot(worldDay, lifeDay, date.year(), date.monthIndex(), date.dayOfMonth(),
                date.dayOfWeek(), date.dayOfYear(), monthName, monthDays, intercalary,
                weekdayName, season, profileId, formatted);
    }

    @Override
    public CalendarSnapshot today(MinecraftServer server) {
        try { return snapshot(server, AboutTimeCalendar.worldDay(server)); }
        catch (Throwable t) { return CalendarSnapshot.UNKNOWN; }
    }

    @Override
    public CalendarSnapshot dateOf(MinecraftServer server, long worldDay) {
        try { return snapshot(server, worldDay); }
        catch (Throwable t) { return CalendarSnapshot.UNKNOWN; }
    }

    @Override
    public long worldDay(MinecraftServer server) {
        try { return server == null ? 0L : AboutTimeCalendar.worldDay(server); }
        catch (Throwable t) { return 0L; }
    }

    @Override
    public long lifeDay(MinecraftServer server) {
        try { return server == null ? 0L : AboutTimeCalendar.lifeDay(server); }
        catch (Throwable t) { return 0L; }
    }

    @Override
    public long lifeTicks(MinecraftServer server) {
        try { return server == null ? 0L : AboutTimeCalendar.lifeTicks(server); }
        catch (Throwable t) { return 0L; }
    }

    @Override
    public long lifeEpochShift(MinecraftServer server) {
        try { return server == null ? 0L : AboutTimeCalendar.lifeEpochShift(server); }
        catch (Throwable t) { return 0L; }
    }

    @Override
    public long worldDayForDate(MinecraftServer server, int displayYear, int month, int day) {
        try { return server == null ? 0L : AboutTimeCalendar.worldDayForDate(server, displayYear, month, day); }
        catch (Throwable t) { return 0L; }
    }

    @Override
    public CalendarProfileSnapshot profile(MinecraftServer server) {
        try {
            if (server == null) return CalendarProfileSnapshot.EMPTY;
            CalendarProfile p = AboutTimeCalendar.activeProfile(server);
            if (p == null) return CalendarProfileSnapshot.EMPTY;
            List<CalendarProfileSnapshot.MonthInfo> months = new ArrayList<>(p.months().size());
            for (int i = 0; i < p.months().size(); i++) {
                MonthDef m = p.months().get(i);
                months.add(new CalendarProfileSnapshot.MonthInfo(i + 1, m.commonName().getString(), m.days(), m.days() == 1));
            }
            List<CalendarProfileSnapshot.WeekdayInfo> wds = new ArrayList<>();
            if (p.weekdays() != null) {
                for (int i = 0; i < p.weekdays().size(); i++) {
                    WeekdayDef w = p.weekdays().get(i);
                    wds.add(new CalendarProfileSnapshot.WeekdayInfo(i, w.longName().getString(), w.shortName().getString()));
                }
            }
            return new CalendarProfileSnapshot(p.id().toString(), p.displayName().getString(),
                    p.daysPerWeek(), p.daysPerYear(), p.leapRules() != null && !p.leapRules().isEmpty(),
                    CalendarStretch.isStretched(p), List.copyOf(months), List.copyOf(wds));
        } catch (Throwable t) {
            return CalendarProfileSnapshot.EMPTY;
        }
    }

    @Override
    public boolean isReady(MinecraftServer server) {
        try {
            return server != null && server.overworld() != null
                    && WorldCalendarSavedData.get(server).calendarInitialized()
                    && AboutTimeCalendar.activeProfile(server) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public CalendarProfileDetails profileDetails(MinecraftServer server) {
        try {
            CalendarProfile p = server == null ? null : AboutTimeCalendar.activeProfile(server);
            return p == null ? CalendarProfileDetails.EMPTY : ProfileDetailsMapper.map(p);
        } catch (Throwable t) {
            return CalendarProfileDetails.EMPTY;
        }
    }

    @Override
    public List<CalendarProfileDetails.Month> monthsForYear(MinecraftServer server, int displayYear) {
        try {
            CalendarProfile p = server == null ? null : AboutTimeCalendar.activeProfile(server);
            return p == null ? List.of() : ProfileDetailsMapper.months(p.monthsForYear(displayYear));
        } catch (Throwable t) {
            return List.of();
        }
    }

    @Override
    public List<String> availableProfileIds() {
        try { return CalendarProfileChoices.listAll(); }
        catch (Throwable t) { return List.of(); }
    }

    @Override
    public Component format(MinecraftServer server, long worldDay, String style) {
        try {
            if (server == null) return Component.empty();
            CalendarDateFormatter.Style s = style == null ? CalendarDateFormatter.Style.MEDIUM
                    : CalendarDateFormatter.Style.byJsonKey(style.toLowerCase(Locale.ROOT));
            return CalendarDateFormatter.format(server, worldDay, s != null ? s : CalendarDateFormatter.Style.MEDIUM);
        } catch (Throwable t) {
            return Component.empty();
        }
    }

    @Override
    public String activeTimeMode(MinecraftServer server) {
        try { return AboutTimeCalendar.activeTimeMode(server); }
        catch (Throwable t) { return "normal"; }
    }

    @Override
    public boolean isRealClockMode(MinecraftServer server) {
        try { return AboutTimeCalendar.isRealClockMode(server); }
        catch (Throwable t) { return false; }
    }

    @Override
    public Optional<CalendarSnapshot> setDate(MinecraftServer server, int displayYear, int month, int day) {
        try {
            if (server == null) return Optional.empty();
            return AboutTimeCalendar.setToDate(server, displayYear, month, day) == null
                    ? Optional.empty() : Optional.of(today(server));
        } catch (Throwable t) {
            return Optional.empty();
        }
    }

    @Override
    public void rebaseYear(MinecraftServer server, int displayYear) {
        try { if (server != null) AboutTimeCalendar.rebaseToDisplayYear(server, displayYear); }
        catch (Throwable ignored) {}
    }

    @Override
    public boolean setProfileOverride(MinecraftServer server, ResourceLocation profileId) {
        try {
            if (server == null) return false;
            if (profileId != null && AboutTimeCalendar.resolveProfileById(profileId) == null) return false;
            AboutTimeCalendar.setProfileOverride(server, profileId);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
