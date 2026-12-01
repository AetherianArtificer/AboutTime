package com.aetherianartificer.abouttime.calendar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

public interface CalendarType {
    ResourceLocation id();

    CalendarDate compute(MinecraftServer server, CalendarProfile profile, long worldDay, int epochYearOffset);

    default long ticksPerDay() { return 24000L; }
}
