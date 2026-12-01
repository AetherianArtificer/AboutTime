package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.CalendarMarkerView;
import net.minecraft.server.MinecraftServer;

import java.util.List;

/** Calendar holidays, birthdays, and dynamic marker providers ({@code monthIndex} and {@code dayOfMonth} are 1-based). */
public interface MarkersApi {

    @FunctionalInterface
    interface MonthMarkerProvider {
        List<CalendarMarkerView> markersForMonth(MinecraftServer server, int year, int monthIndex);
    }

    List<CalendarMarkerView> forToday(MinecraftServer server);

    List<CalendarMarkerView> forDay(MinecraftServer server, int year, int monthIndex, int dayOfMonth);

    List<CalendarMarkerView> forMonth(MinecraftServer server, int year, int monthIndex);

    Subscription registerProvider(String sourceId, MonthMarkerProvider provider);

    void broadcastRefresh(MinecraftServer server);
}
