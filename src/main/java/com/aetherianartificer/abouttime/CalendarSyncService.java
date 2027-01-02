package com.aetherianartificer.abouttime;

import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarStickerServer;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSyncPayload;
import com.aetherianartificer.abouttime.calendar.CalendarSyncPayload;
import com.aetherianartificer.abouttime.calendar.ComponentSync;
import com.aetherianartificer.abouttime.calendar.Era;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.compat.colony.VillagerBirthdays;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.events.CalendarMarkersSyncPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if neoforge {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
//?}
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CalendarSyncService {
    private static final int PLACE_CHECK_TICKS = 100;
    private static final double SAME_PLACE = 16;
    private static final Map<UUID, Reading> READINGS = new HashMap<>();

    private record Reading(GlobalPos place, List<CalendarMarker> birthdays) {}

    private CalendarSyncService() {}

    @Nullable
    public static CalendarSyncPayload buildCalendarSync(MinecraftServer server) {
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        if (profile == null) return null;
        CalendarDate today = AboutTimeCalendar.today(server);
        long worldDay = AboutTimeCalendar.worldDay(server);
        int epoch = AboutTimeCalendar.epochYearOffset(server);

        List<MonthDef> yearMonths = profile.monthsForYear(today.year());
        String[] curMonthKf = (today.monthIndex() >= 1 && today.monthIndex() <= yearMonths.size())
                ? ComponentSync.extract(yearMonths.get(today.monthIndex() - 1).commonName())
                : new String[]{"", ""};
        String[] profileKf = ComponentSync.extract(profile.displayName());
        String seasonKey = today.season() != null ? today.season().translationKey() : "";
        String[] suffixKf = profile.yearSuffix() != null ? ComponentSync.extract(profile.yearSuffix()) : new String[]{"", ""};

        List<String> monthKeys = new ArrayList<>(profile.months().size());
        List<String> monthFallbacks = new ArrayList<>(profile.months().size());
        List<Integer> monthDays = new ArrayList<>(profile.months().size());
        for (MonthDef m : profile.months()) {
            String[] kf = ComponentSync.extract(m.commonName());
            monthKeys.add(kf[0]);
            monthFallbacks.add(kf[1]);
            monthDays.add(m.days());
        }

        List<String> wdLongKeys = new ArrayList<>(), wdLongFallbacks = new ArrayList<>();
        List<String> wdShortKeys = new ArrayList<>(), wdShortFallbacks = new ArrayList<>();
        if (profile.weekdays() != null) {
            for (WeekdayDef wd : profile.weekdays()) {
                String[] lkf = ComponentSync.extract(wd.longName());
                String[] skf = ComponentSync.extract(wd.shortName());
                wdLongKeys.add(lkf[0]); wdLongFallbacks.add(lkf[1]);
                wdShortKeys.add(skf[0]); wdShortFallbacks.add(skf[1]);
            }
        }

        List<String> eraKeys = new ArrayList<>(), eraFallbacks = new ArrayList<>();
        List<Integer> eraStarts = new ArrayList<>(), eraFirsts = new ArrayList<>(), eraDirs = new ArrayList<>();
        if (profile.eras() != null) {
            for (Era era : profile.eras()) {
                String[] kf = ComponentSync.extract(era.name());
                eraKeys.add(kf[0]); eraFallbacks.add(kf[1]);
                eraStarts.add(era.startYear()); eraFirsts.add(era.firstYearDisplayedAs());
                eraDirs.add(era.direction() == Era.Direction.DESCENDING ? 1 : 0);
            }
        }

        return new CalendarSyncPayload(
                worldDay, today.year(), today.monthIndex(), today.dayOfMonth(),
                today.dayOfYear(), today.dayOfWeek(),
                curMonthKf[0], curMonthKf[1], profileKf[0], profileKf[1], seasonKey,
                profile.daysPerWeek(), epoch, suffixKf[0], suffixKf[1],
                monthKeys, monthFallbacks, monthDays,
                wdLongKeys, wdLongFallbacks, wdShortKeys, wdShortFallbacks,
                eraKeys, eraFallbacks, eraStarts, eraFirsts, eraDirs,
                profile.leapRules() != null ? profile.leapRules() : List.of()
        );
    }

    public static void syncPlayer(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        MinecraftServer server = player.getServer();
        CalendarSyncPayload cal = buildCalendarSync(server);
        if (cal != null) send(player, cal);
        send(player, CalendarStickerServer.snapshotFor(server, player));
        showMarkers(player, player.serverLevel(), player.blockPosition());
    }

    public static void broadcastCalendar(MinecraftServer server) {
        if (server == null) return;
        CalendarSyncPayload payload = buildCalendarSync(server);
        if (payload == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) send(sp, payload);
    }

    public static void broadcastStickers(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            send(sp, CalendarStickerServer.snapshotFor(server, sp));
        }
    }

    public static void broadcastMarkers(MinecraftServer server) {
        if (server == null) return;
        List<CalendarMarker> shared = sharedMarkers(server);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            Reading last = READINGS.get(sp.getUUID());
            GlobalPos place = last != null && isStillAt(sp, last) ? last.place() : whereIs(sp);
            sendMarkers(sp, new Reading(place, birthdaysAt(server, place)), shared);
        }
    }

    /** Shows the birthdays that belong at {@code pos}, where the player is reading a calendar. */
    public static void showMarkers(ServerPlayer player, ServerLevel level, BlockPos pos) {
        GlobalPos place = GlobalPos.of(level.dimension(), pos.immutable());
        sendMarkers(player, new Reading(place, birthdaysAt(level.getServer(), place)), sharedMarkers(level.getServer()));
    }

    /** Keeps today's birthdays on screen and in tooltips to those of the village the player has walked into. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % PLACE_CHECK_TICKS != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Reading last = READINGS.get(player.getUUID());
            if (last != null && isStillAt(player, last)) continue;
            GlobalPos place = whereIs(player);
            Reading next = new Reading(place, birthdaysAt(server, place));
            if (last != null && last.birthdays().equals(next.birthdays())) READINGS.put(player.getUUID(), next);
            else sendMarkers(player, next, sharedMarkers(server));
        }
    }

    public static void resetSessionState() {
        READINGS.clear();
    }

    private static List<CalendarMarker> sharedMarkers(MinecraftServer server) {
        return CalendarMarkers.forCurrentYear(server, VillagerBirthdays.SOURCE_ID);
    }

    private static List<CalendarMarker> birthdaysAt(MinecraftServer server, GlobalPos place) {
        ServerLevel level = server.getLevel(place.dimension());
        CalendarDate today = AboutTimeCalendar.today(server);
        return level == null || today == CalendarDate.UNKNOWN ? List.of() : VillagerBirthdays.around(level, place.pos(), today.year());
    }

    private static void sendMarkers(ServerPlayer player, Reading reading, List<CalendarMarker> shared) {
        READINGS.put(player.getUUID(), reading);
        List<CalendarMarker> all = new ArrayList<>(shared);
        all.addAll(reading.birthdays());
        send(player, new CalendarMarkersSyncPayload(all));
    }

    private static GlobalPos whereIs(ServerPlayer player) {
        return GlobalPos.of(player.level().dimension(), player.blockPosition());
    }

    private static boolean isStillAt(ServerPlayer player, Reading reading) {
        return reading.place().dimension().equals(player.level().dimension())
                && reading.place().pos().closerThan(player.blockPosition(), SAME_PLACE);
    }

    //? if neoforge {
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
    //?} else if forge {
    /*public static void send(ServerPlayer player, Object payload) {
        AboutTimeNetwork.sendToPlayer(player, payload);
    }
    *///?}
}
