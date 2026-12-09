package com.aetherianartificer.abouttime.time;

import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LunarEvents {
    public interface Provider {
        Optional<LunarEvent> activeEvent(Level level);

        default List<CalendarMarker> forecastForMonth(MinecraftServer server, int year, int monthIndex) {
            return List.of();
        }
    }

    private record Entry(String id, int priority, Provider provider) {}

    private static final CopyOnWriteArrayList<Entry> PROVIDERS = new CopyOnWriteArrayList<>();

    static {
        CalendarMarkers.registerProvider("abouttime:lunar", LunarEvents::collectForecastMarkers);
    }

    private LunarEvents() {}

    public static void register(String id, int priority, Provider provider) {
        if (id == null || id.isBlank() || provider == null) return;
        PROVIDERS.removeIf(e -> e.id.equals(id));
        PROVIDERS.add(new Entry(id, priority, provider));
        PROVIDERS.sort(Comparator.comparingInt(Entry::priority).reversed());
    }

    public static Optional<LunarEvent> active(Level level) {
        if (level == null) return Optional.empty();
        for (Entry e : PROVIDERS) {
            try {
                Optional<LunarEvent> res = e.provider.activeEvent(level);
                if (res != null && res.isPresent()) return res;
            } catch (Throwable ignored) {}
        }
        return Optional.empty();
    }

    public static int redstonePower(Level level) {
        Optional<LunarEvent> special = active(level);
        if (special.isPresent() && special.get().special()) {
            return Math.max(0, Math.min(15, special.get().redstonePower()));
        }
        return MoonPhase.forLevel(level).redstonePower();
    }

    private static List<CalendarMarker> collectForecastMarkers(MinecraftServer server, int year, int monthIndex) {
        if (server == null || PROVIDERS.isEmpty() || !AboutTimeSettings.showLunarForecasts()) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        for (Entry e : PROVIDERS) {
            try {
                List<CalendarMarker> list = e.provider.forecastForMonth(server, year, monthIndex);
                if (list != null) out.addAll(list);
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
