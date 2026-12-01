package com.aetherianartificer.abouttime.calendar.types;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarType;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import com.aetherianartificer.abouttime.compat.calendar.bridge.TfcBridge;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

public class TfcMath implements CalendarType {
    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "tfc_math");
    private static final int TFC_BASE_YEAR = 1000;
    private static final int MONTHS_PER_YEAR = 12;
    private static final int TFC_DAYS_PER_WEEK = 7;
    private final VanillaMath delegate = new VanillaMath();

    @Override
    public ResourceLocation id() { return ID; }

    @Override
    public CalendarDate compute(MinecraftServer server, CalendarProfile profile, long worldDay, int epochYearOffset) {
        if (server != null) {
            ServerLevel overworld = server.overworld();
            Optional<TfcBridge.TfcState> live = overworld == null ? Optional.empty() : TfcBridge.currentState(overworld);
            if (live.isPresent()) {
                TfcBridge.TfcState s = live.get();
                int daysInMonth = s.daysInMonth();
                long daysPerYear = (long) MONTHS_PER_YEAR * daysInMonth;
                long counterToday = WorldCalendarSavedData.get(server).worldDayCounter();
                long abs = s.absDay() - (counterToday - worldDay);

                int year = TFC_BASE_YEAR + (int) Math.floorDiv(abs, daysPerYear) + epochYearOffset;
                int dayOfYear0 = (int) Math.floorMod(abs, daysPerYear);
                int month0 = dayOfYear0 / daysInMonth;
                int dayOfMonth = dayOfYear0 - month0 * daysInMonth + 1;
                int dayOfWeek = (int) Math.floorMod(abs, (long) TFC_DAYS_PER_WEEK);
                Season season = worldDay == counterToday && AboutTimeSettings.seasons() ? s.season() : null;
                return new CalendarDate(year, month0 + 1, dayOfMonth, dayOfWeek, dayOfYear0 + 1, season);
            }
        }
        return delegate.compute(server, profile, worldDay, epochYearOffset + TFC_BASE_YEAR);
    }
}
