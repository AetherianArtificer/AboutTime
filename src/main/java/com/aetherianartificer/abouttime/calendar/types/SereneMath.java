package com.aetherianartificer.abouttime.calendar.types;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarType;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneBridge;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

public class SereneMath implements CalendarType {
    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "serene_math");
    private final VanillaMath delegate = new VanillaMath();

    @Override
    public ResourceLocation id() { return ID; }

    @Override
    public CalendarDate compute(MinecraftServer server, CalendarProfile profile, long worldDay, int epochYearOffset) {
        CalendarDate base = delegate.compute(server, profile, worldDay, epochYearOffset);
        if (server == null) return base;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return base;
        Optional<SereneBridge.SereneState> live = SereneBridge.currentState(overworld);
        if (live.isEmpty()) return base;
        SereneBridge.SereneState s = live.get();
        int subDays = s.subSeasonDays();
        int daysPerCycle = s.daysPerCycle();
        if (subDays <= 0 || daysPerCycle <= 0) return base;

        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        long counterToday = data.worldDayCounter();
        int cycleCount = data.sereneCycleCount();

        long absToday = (long) cycleCount * daysPerCycle + s.dayOfYear();
        long abs = absToday - (counterToday - worldDay);

        int year = (int) Math.floorDiv(abs, (long) daysPerCycle) + epochYearOffset;
        int dayOfYear0 = (int) Math.floorMod(abs, (long) daysPerCycle);
        int monthIndex0;
        int dayOfMonth;
        if (profile.months().size() == 12) {
            monthIndex0 = Math.min(11, dayOfYear0 / subDays);
            dayOfMonth = dayOfYear0 - monthIndex0 * subDays + 1;
        } else {
            int seasonDays = subDays * 3;
            monthIndex0 = Math.min(3, dayOfYear0 / seasonDays);
            dayOfMonth = dayOfYear0 - monthIndex0 * seasonDays + 1;
        }
        int dpw = Math.max(1, profile.daysPerWeek());
        int dayOfWeek = (int) Math.floorMod(abs, (long) dpw);
        Season season = worldDay == counterToday && AboutTimeSettings.seasons() ? s.season() : null;

        return new CalendarDate(year, monthIndex0 + 1, dayOfMonth, dayOfWeek, dayOfYear0 + 1, season);
    }
}
