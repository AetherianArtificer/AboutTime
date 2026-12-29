package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileDetails;
import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileSnapshot;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Optional;

/** Calendar reads, formatting, and admin-safe mutations. */
public interface CalendarApi {

    /** True once this world's date is settled. Before that, dates can still change on the first server tick. */
    boolean isReady(MinecraftServer server);

    CalendarSnapshot today(MinecraftServer server);

    CalendarSnapshot dateOf(MinecraftServer server, long worldDay);

    long worldDay(MinecraftServer server);

    /** Biological/simulation day counter unaffected by admin date relabeling. */
    long lifeDay(MinecraftServer server);

    /**
     * Ticks that passed for living things: ordinary time, nights slept through, and 24000 for each real-clock catch-up
     * day. It never goes back, and changing the date does not move it. {@code floorDiv(lifeTicks, 24000)} is always
     * {@link #lifeDay}.
     *
     * <p>It follows the world's time of day, so it stands still while the daylight cycle is off and takes longer over
     * longer days. Setting the clock back, or ahead by more than a week, does not move it either. The hour then differs
     * from the world's until the next day starts: it waits at the end of its day, or skips what is left of it.</p>
     *
     * <p>Like {@link #lifeDay}, it is right as soon as the overworld exists, before {@link #isReady} and the first tick.
     * Days the real clock has to catch up on are added on that first tick.</p>
     */
    long lifeTicks(MinecraftServer server);

    long lifeEpochShift(MinecraftServer server);

    long worldDayForDate(MinecraftServer server, int displayYear, int month, int day);

    CalendarProfileSnapshot profile(MinecraftServer server);

    /** The whole active calendar, with translatable names, eras, date formats and leap rules. */
    CalendarProfileDetails profileDetails(MinecraftServer server);

    /** The months of one year, with leap rules applied. */
    List<CalendarProfileDetails.Month> monthsForYear(MinecraftServer server, int displayYear);

    List<String> availableProfileIds();

    Component format(MinecraftServer server, long worldDay, String style);

    String activeTimeMode(MinecraftServer server);

    boolean isRealClockMode(MinecraftServer server);

    Optional<CalendarSnapshot> setDate(MinecraftServer server, int displayYear, int month, int day);

    void rebaseYear(MinecraftServer server, int displayYear);

    boolean setProfileOverride(MinecraftServer server, ResourceLocation profileId);
}
