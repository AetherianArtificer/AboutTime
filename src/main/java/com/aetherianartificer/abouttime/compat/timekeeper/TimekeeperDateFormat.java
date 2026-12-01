package com.aetherianartificer.abouttime.compat.timekeeper;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class TimekeeperDateFormat {
    private TimekeeperDateFormat() {}

    public static String tooltipString() {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return "";
        Component date = CalendarDateFormatter.formatClient(snap,
                CalendarDateFormatter.Style.MEDIUM,
                snap.year(), snap.monthIndex(), snap.dayOfMonth(), snap.dayOfWeek());
        Component yearLine = Component.translatableWithFallback(
                "abouttime.calendar.timekeeper.tooltip.year",
                "Year %s",
                snap.year());
        return date.getString() + "\n" + yearLine.getString();
    }

    public static Component chatComponent(MinecraftServer server) {
        return CalendarDateFormatter.formatToday(server, CalendarDateFormatter.Style.MEDIUM);
    }
}
