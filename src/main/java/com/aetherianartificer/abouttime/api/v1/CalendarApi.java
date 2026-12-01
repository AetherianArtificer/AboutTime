package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileSnapshot;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Optional;

/** Calendar reads, formatting, and admin-safe mutations. */
public interface CalendarApi {

    CalendarSnapshot today(MinecraftServer server);

    CalendarSnapshot dateOf(MinecraftServer server, long worldDay);

    long worldDay(MinecraftServer server);

    /** Biological/simulation day counter unaffected by admin date relabeling. */
    long lifeDay(MinecraftServer server);

    long lifeEpochShift(MinecraftServer server);

    long worldDayForDate(MinecraftServer server, int displayYear, int month, int day);

    CalendarProfileSnapshot profile(MinecraftServer server);

    List<String> availableProfileIds();

    Component format(MinecraftServer server, long worldDay, String style);

    String activeTimeMode(MinecraftServer server);

    boolean isRealClockMode(MinecraftServer server);

    Optional<CalendarSnapshot> setDate(MinecraftServer server, int displayYear, int month, int day);

    void rebaseYear(MinecraftServer server, int displayYear);

    boolean setProfileOverride(MinecraftServer server, ResourceLocation profileId);
}
