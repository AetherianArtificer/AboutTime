package com.aetherianartificer.abouttime.advancement;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.v1.event.CalendarRolloverEvent;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSavedData;
import com.aetherianartificer.abouttime.calendar.LeapRule;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AboutTimeAdvancements {
    private static final String CRITERION = "done";
    private static final int STICKER_COLLECTOR_GOAL = 10;

    // Set when real_clock offline catch-up fires at server boot so the first joining player still gets the advancement.
    private static volatile boolean catchupOccurredThisSession;

    private AboutTimeAdvancements() {}

    public static void resetSessionState() {
        catchupOccurredThisSession = false;
    }

    public static void grant(ServerPlayer player, String path) {
        if (player == null || path == null || path.isEmpty()) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ResourceLocation id = DataPackLang.rl(AboutTime.MOD_ID, path);
        //? if >=1.21 {
        var holder = server.getAdvancements().get(id);
        if (holder != null) {
            player.getAdvancements().award(holder, CRITERION);
        }
        //?} else {
        /*var adv = server.getAdvancements().getAdvancement(id);
        if (adv != null) {
            player.getAdvancements().award(adv, CRITERION);
        }
        *///?}
    }

    public static void grantAll(MinecraftServer server, String path) {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            grant(player, path);
        }
    }

    public static void onCalendarPlaced(ServerPlayer player, BlockState state) {
        grant(player, "hang_calendar");
        if (state.hasProperty(CalendarBlock.ATTACH_FACE)
                && state.getValue(CalendarBlock.ATTACH_FACE) == AttachFace.CEILING) {
            grant(player, "ceiling_calendar");
        }
        if (state.hasProperty(CalendarBlock.WATERLOGGED)
                && state.getValue(CalendarBlock.WATERLOGGED)) {
            grant(player, "waterlogged_calendar");
        }
    }

    public static void onCalendarOpened(ServerPlayer player) {
        grant(player, "open_calendar");
        if (player != null && isFestiveHolidayDate(player.getServer())) {
            grant(player, "festive_holiday");
        }
    }

    public static boolean isFestiveHolidayDate(MinecraftServer server) {
        LocalDate real = LocalDate.now();
        if (real.getMonthValue() == 12 && real.getDayOfMonth() >= 24 && real.getDayOfMonth() <= 26) {
            return true;
        }
        if (server == null) return false;
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        CalendarDate today = AboutTimeCalendar.today(server);
        return profile != null
                && today != CalendarDate.UNKNOWN
                && profile.months().size() == 12
                && today.monthIndex() == 12
                && today.dayOfMonth() >= 24
                && today.dayOfMonth() <= 26;
    }

    public static void onDateDetectorUsed(ServerPlayer player) {
        grant(player, "date_detector");
    }

    public static void onHourglassFlipped(ServerPlayer player) {
        grant(player, "hourglass");
    }

    public static void onStickerPlaced(ServerPlayer player, CalendarSticker sticker, CalendarStickerSavedData data) {
        grant(player, "place_sticker");
        if (sticker.isPublic()) {
            grant(player, "public_sticker");
        }
        UUID id = player.getUUID();
        int count = 0;
        for (CalendarSticker s : data.all()) {
            if (id.equals(s.placedBy())) count++;
        }
        if (count >= STICKER_COLLECTOR_GOAL) {
            grant(player, "sticker_collector");
        }
    }

    public static void onStickerModified(ServerPlayer player) {
        grant(player, "edit_sticker");
    }

    public static void onDayRollover(MinecraftServer server, List<CalendarRolloverEvent.Kind> kinds,
                                     CalendarSnapshot after, CalendarRolloverEvent.Cause cause) {
        if (server == null) return;
        if (cause == CalendarRolloverEvent.Cause.REAL_CLOCK_CATCHUP) {
            catchupOccurredThisSession = true;
            grantAll(server, "offline_catchup");
        }
        grantAll(server, "new_day");
        if (kinds.contains(CalendarRolloverEvent.Kind.SEASON)) {
            grantAll(server, "new_season");
        }
        if (kinds.contains(CalendarRolloverEvent.Kind.YEAR)) {
            grantAll(server, "new_year");
        }
        if (isLeapDay(AboutTimeCalendar.activeProfile(server), after.year(), after.month(), after.dayOfMonth())) {
            grantAll(server, "leap_day");
        }
    }

    public static void onHolidayTriggered(MinecraftServer server) {
        grantAll(server, "holiday_witness");
    }

    public static void onPlayerLogin(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) return;
        if (catchupOccurredThisSession) {
            grant(player, "offline_catchup");
        }
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        CalendarDate today = AboutTimeCalendar.today(server);
        if (isLeapDay(profile, today.year(), today.monthIndex(), today.dayOfMonth())) {
            grant(player, "leap_day");
        }
    }

    public static void onCalendarCommandModified(CommandSourceStack source) {
        if (source != null && source.getEntity() instanceof ServerPlayer player) {
            grant(player, "time_traveler");
        }
    }

    public static boolean isLeapDay(CalendarProfile profile, int year, int monthIndex, int dayOfMonth) {
        if (profile == null || profile.leapRules() == null || profile.leapRules().isEmpty()) return false;
        List<MonthDef> base = profile.months();
        List<MonthDef> actual = profile.monthsForYear(year);
        if (monthIndex < 1 || monthIndex > actual.size()) return false;
        MonthDef currentMonth = actual.get(monthIndex - 1);
        if (dayOfMonth < 1 || dayOfMonth > currentMonth.days()) return false;

        for (LeapRule rule : profile.leapRules()) {
            if (!rule.when().test(year)) continue;
            LeapRule.Action action = rule.action();
            if (action instanceof LeapRule.AdjustDays adj && adj.delta() > 0) {
                int idx = adj.monthIndex();
                if (idx == monthIndex && idx >= 1 && idx <= base.size()
                        && currentMonth.days() > base.get(idx - 1).days()
                        && dayOfMonth > base.get(idx - 1).days()) {
                    return true;
                }
            } else if (action instanceof LeapRule.InsertMonth ins) {
                if (currentMonth.equals(ins.month())) {
                    return true;
                }
            }
        }
        return false;
    }
}
