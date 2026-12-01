package com.aetherianartificer.abouttime.api.v1.event;

import com.aetherianartificer.abouttime.api.v1.model.CalendarMarkerView;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import net.minecraft.server.MinecraftServer;

public record CalendarDayEventTriggeredEvent(
        MinecraftServer server,
        CalendarMarkerView marker,
        CalendarSnapshot date
) implements AboutTimeEvent {}
