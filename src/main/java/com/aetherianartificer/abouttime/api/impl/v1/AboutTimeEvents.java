package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.event.AboutTimeEvent;
import com.aetherianartificer.abouttime.api.v1.event.CalendarChangedEvent;
import com.aetherianartificer.abouttime.api.v1.event.CalendarDayEventTriggeredEvent;
import com.aetherianartificer.abouttime.api.v1.event.CalendarRolloverEvent;
import com.aetherianartificer.abouttime.api.v1.model.CalendarMarkerView;
import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
//? if neoforge {
import net.neoforged.neoforge.common.NeoForge;
//?} else if forge {
/*import net.minecraftforge.common.MinecraftForge;
*///?}

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class AboutTimeEvents {
    private static final Map<Class<?>, CopyOnWriteArrayList<Consumer<?>>> LISTENERS = new ConcurrentHashMap<>();

    private AboutTimeEvents() {}

    public static <E extends AboutTimeEvent> Subscription subscribe(Class<E> type, Consumer<E> listener) {
        if (type == null || listener == null) return () -> {};
        CopyOnWriteArrayList<Consumer<?>> list = LISTENERS.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>());
        list.add(listener);
        return () -> list.remove(listener);
    }

    @SuppressWarnings("unchecked")
    public static <E extends AboutTimeEvent> void post(E event) {
        if (event == null) return;
        CopyOnWriteArrayList<Consumer<?>> list = LISTENERS.get(event.getClass());
        if (list != null) {
            for (Consumer<?> raw : list) {
                try {
                    ((Consumer<E>) raw).accept(event);
                } catch (Throwable t) {
                    AboutTime.LOGGER.warn("[Events] Listener threw for {}: {}", event.getClass().getSimpleName(), t.getMessage());
                }
            }
        }
        try {
            //? if neoforge {
            NeoForge.EVENT_BUS.post(new AboutTimeBusEvent(event));
            //?} else if forge {
            /*MinecraftForge.EVENT_BUS.post(new AboutTimeBusEvent(event));
            *///?}
        } catch (Throwable ignored) {
        }
    }

    public static void onDayRollover(MinecraftServer server, int daysAdvanced, CalendarRolloverEvent.Cause cause) {
        if (server == null || daysAdvanced <= 0) return;
        try {
            long today = AboutTimeCalendar.worldDay(server);
            long yesterday = today - daysAdvanced;
            CalendarSnapshot before = CalendarApiImpl.snapshot(server, yesterday);
            CalendarSnapshot after = CalendarApiImpl.snapshot(server, today);
            List<CalendarRolloverEvent.Kind> kinds = new ArrayList<>();
            kinds.add(CalendarRolloverEvent.Kind.DAY);
            CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
            int daysPerWeek = profile == null ? 7 : Math.max(1, profile.daysPerWeek());
            if (Math.floorDiv(today, daysPerWeek) != Math.floorDiv(yesterday, daysPerWeek)) {
                kinds.add(CalendarRolloverEvent.Kind.WEEK);
            }
            if (before.month() != after.month() || before.year() != after.year()) {
                kinds.add(CalendarRolloverEvent.Kind.MONTH);
            }
            if (!before.season().equals(after.season()) && !after.season().isEmpty()) {
                kinds.add(CalendarRolloverEvent.Kind.SEASON);
            }
            if (before.year() != after.year()) {
                kinds.add(CalendarRolloverEvent.Kind.YEAR);
            }
            post(new CalendarRolloverEvent(server, List.copyOf(kinds), before, after, daysAdvanced, cause));
            AboutTimeAdvancements.onDayRollover(server, kinds, after, cause);

            List<CalendarMarker> todayMarkers = CalendarMarkers.forDay(server, after.year(), after.month(), after.dayOfMonth());
            if (!todayMarkers.isEmpty()) {
                AboutTimeAdvancements.onHolidayTriggered(server);
            }
            for (CalendarMarker m : todayMarkers) {
                CalendarMarkerView view = MarkersApiImpl.toView(m);
                post(new CalendarDayEventTriggeredEvent(server, view, after));
                if (m.notifyOnRollover() && AboutTimeSettings.announceHolidays()) {
                    Component msg = Component.translatableWithFallback(
                            "abouttime.event.announce",
                            "Today is %s!",
                            m.titleComponent()
                    ).withStyle(ChatFormatting.GOLD);
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        player.displayClientMessage(msg, false);
                    }
                }
            }
        } catch (Throwable t) {
            AboutTime.LOGGER.warn("[Events] Failed dispatching day rollover: {}", t.getMessage());
        }
    }

    public static void fireCalendarChanged(MinecraftServer server, CalendarChangedEvent.ChangeKind kind) {
        if (server == null) return;
        try {
            CalendarSnapshot now = CalendarApiImpl.snapshot(server, AboutTimeCalendar.worldDay(server));
            post(new CalendarChangedEvent(server, now, kind));
        } catch (Throwable t) {
            AboutTime.LOGGER.warn("[Events] Failed dispatching calendar change: {}", t.getMessage());
        }
    }
}
