package com.aetherianartificer.abouttime.calendar.types;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarStretch;
import com.aetherianartificer.abouttime.calendar.CalendarType;
import com.aetherianartificer.abouttime.calendar.LeapEngine;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.SeasonClock;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

public class VanillaMath implements CalendarType {
    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "vanilla_math");

    @Override
    public ResourceLocation id() { return ID; }

    @Override
    public CalendarDate compute(MinecraftServer server, CalendarProfile profile, long worldDay, int epochYearOffset) {
        if (profile.months().isEmpty()) return CalendarDate.UNKNOWN;
        int dpw = profile.daysPerWeek();
        long day = worldDay + CalendarStretch.shift(server, profile);
        LeapEngine.Split split = LeapEngine.splitWorldDay(profile.months(), profile.leapRules(),
                day, epochYearOffset);
        int weekdayOffset = AboutTimeCalendar.weekdayOffset(server, profile, epochYearOffset);
        int dayOfWeek = (int) Math.floorMod(worldDay + weekdayOffset, (long) dpw);
        Season season = server != null
                && worldDay == WorldCalendarSavedData.get(server).worldDayCounter()
                ? SeasonClock.season(server) : null;
        return new CalendarDate(split.year(), split.monthIndex(), split.dayOfMonth(),
                dayOfWeek, split.dayOfYear(), season);
    }
}
