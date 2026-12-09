package com.aetherianartificer.abouttime.calendar.types;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarType;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import com.aetherianartificer.abouttime.compat.calendar.bridge.EclipticBridge;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

public class EclipticMath implements CalendarType {
    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "ecliptic_math");
    private static final int TERMS_PER_YEAR = 24;
    private final VanillaMath delegate = new VanillaMath();

    @Override
    public ResourceLocation id() { return ID; }

    @Override
    public CalendarDate compute(MinecraftServer server, CalendarProfile profile, long worldDay, int epochYearOffset) {
        CalendarDate base = delegate.compute(server, profile, worldDay, epochYearOffset);
        if (server == null) return base;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return base;
        Optional<EclipticBridge.EclipticState> live = EclipticBridge.currentState(overworld);
        if (live.isEmpty()) return base;
        EclipticBridge.EclipticState s = live.get();
        int termLen = s.termLength();
        if (termLen <= 0) return base;
        int daysPerYear = TERMS_PER_YEAR * termLen;

        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        long counterToday = data.worldDayCounter();
        long absToday = s.absDay();
        long abs = absToday - (counterToday - worldDay);

        int year = (int) Math.floorDiv(abs, (long) daysPerYear) + epochYearOffset;
        int dayOfYear0 = (int) Math.floorMod(abs, (long) daysPerYear);
        int monthIndex0;
        int dayOfMonth;
        if (profile.months().size() == TERMS_PER_YEAR) {
            monthIndex0 = Math.min(TERMS_PER_YEAR - 1, dayOfYear0 / termLen);
            dayOfMonth = dayOfYear0 - monthIndex0 * termLen + 1;
        } else {
            int seasonDays = termLen * 6;
            monthIndex0 = Math.min(3, dayOfYear0 / seasonDays);
            dayOfMonth = dayOfYear0 - monthIndex0 * seasonDays + 1;
        }
        int dpw = Math.max(1, profile.daysPerWeek());
        int dayOfWeek = (int) Math.floorMod(abs, (long) dpw);
        Season season = worldDay == counterToday && AboutTimeSettings.seasons() ? s.season() : null;

        return new CalendarDate(year, monthIndex0 + 1, dayOfMonth, dayOfWeek, dayOfYear0 + 1, season);
    }
}
