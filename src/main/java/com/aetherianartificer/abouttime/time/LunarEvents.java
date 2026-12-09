package com.aetherianartificer.abouttime.time;

import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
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

    private record ActiveCache(
            WeakReference<Level> levelRef,
            long gameTime,
            long dayTime,
            boolean raining,
            Optional<LunarEvent> value
    ) {}

    private static final CopyOnWriteArrayList<Entry> PROVIDERS = new CopyOnWriteArrayList<>();
    private static volatile @Nullable ActiveCache clientActiveCache;
    private static volatile @Nullable ActiveCache serverActiveCache;

    static {
        CalendarMarkers.registerProvider("abouttime:lunar", LunarEvents::collectForecastMarkers);
    }

    private LunarEvents() {}

    public static void register(String id, int priority, Provider provider) {
        if (id == null || id.isBlank() || provider == null) return;
        PROVIDERS.removeIf(e -> e.id.equals(id));
        PROVIDERS.add(new Entry(id, priority, provider));
        PROVIDERS.sort(Comparator.comparingInt(Entry::priority).reversed());
        invalidateCache();
    }

    public static void invalidateCache() {
        clientActiveCache = null;
        serverActiveCache = null;
    }

    public static Optional<LunarEvent> active(Level level) {
        if (level == null || PROVIDERS.isEmpty()) return Optional.empty();
        long gameTime = level.getGameTime();
        long dayTime = level.getDayTime();
        boolean raining = level.isRaining();

        ActiveCache cached = level.isClientSide() ? clientActiveCache : serverActiveCache;
        if (cached != null
                && cached.levelRef.get() == level
                && cached.gameTime == gameTime
                && cached.dayTime == dayTime
                && cached.raining == raining) {
            return cached.value;
        }

        Optional<LunarEvent> resolved = Optional.empty();
        for (Entry e : PROVIDERS) {
            try {
                Optional<LunarEvent> res = e.provider.activeEvent(level);
                if (res != null && res.isPresent()) {
                    resolved = res;
                    break;
                }
            } catch (Throwable ignored) {}
        }

        ActiveCache next = new ActiveCache(new WeakReference<>(level), gameTime, dayTime, raining, resolved);
        if (level.isClientSide()) clientActiveCache = next;
        else serverActiveCache = next;
        return resolved;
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
