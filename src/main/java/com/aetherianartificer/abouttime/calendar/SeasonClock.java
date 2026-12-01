package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.compat.calendar.bridge.EclipticBridge;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneBridge;
import com.aetherianartificer.abouttime.compat.calendar.bridge.TfcBridge;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class SeasonClock {
    public record State(String provider, double phase, int yearDays, @Nullable Season season) {}

    @FunctionalInterface
    public interface Provider {
        Optional<State> read(ServerLevel level);
    }

    private record Entry(String id, int priority, Provider provider) {}

    private static final CopyOnWriteArrayList<Entry> PROVIDERS = new CopyOnWriteArrayList<>();

    static {
        registerProvider("tfc", 300, SeasonClock::readTfc);
        registerProvider("ecliptic", 200, SeasonClock::readEcliptic);
        registerProvider("serene", 100, SeasonClock::readSerene);
    }

    private SeasonClock() {}

    public static void registerProvider(String id, int priority, Provider provider) {
        if (id == null || id.isBlank() || provider == null) return;
        PROVIDERS.removeIf(e -> e.id().equals(id));
        PROVIDERS.add(new Entry(id, priority, provider));
        PROVIDERS.sort(Comparator.comparingInt(Entry::priority).reversed().thenComparing(Entry::id));
        invalidateCache();
    }

    public static void unregisterProvider(String id) {
        if (id == null) return;
        if (PROVIDERS.removeIf(e -> e.id().equals(id))) {
            invalidateCache();
        }
    }

    public static List<String> providerIds() {
        return PROVIDERS.stream().map(Entry::id).toList();
    }

    public static Optional<State> current(MinecraftServer server) {
        return server == null ? Optional.empty() : current(server.overworld());
    }

    private static WeakReference<ServerLevel> cachedLevel = new WeakReference<>(null);
    private static long cachedTick = Long.MIN_VALUE;
    private static Optional<State> cached = Optional.empty();

    public static synchronized void invalidateCache() {
        cachedLevel = new WeakReference<>(null);
        cachedTick = Long.MIN_VALUE;
        cached = Optional.empty();
    }

    /**
     * The season clock. With {@code shared:seasons} off the year still has a phase (calendars that follow a
     * seasonal mod keep their alignment) but no season is reported.
     */
    public static synchronized Optional<State> current(ServerLevel level) {
        if (level == null) return Optional.empty();
        long tick = level.getGameTime();
        if (cachedLevel.get() != level || cachedTick != tick) {
            cached = read(level);
            cachedLevel = new WeakReference<>(level);
            cachedTick = tick;
        }
        if (!AboutTimeSettings.seasons()) {
            return cached.map(s -> s.season() == null ? s : new State(s.provider(), s.phase(), s.yearDays(), null));
        }
        return cached;
    }

    private static Optional<State> read(ServerLevel level) {
        for (Entry entry : PROVIDERS) {
            try {
                Optional<State> result = entry.provider().read(level);
                if (result != null && result.isPresent()) return result;
            } catch (Throwable ignored) {
            }
        }
        return Optional.empty();
    }

    private static Optional<State> readTfc(ServerLevel level) {
        if (!ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)) return Optional.empty();
        double dayFraction = Math.floorMod(level.getDayTime(), 24000L) / 24000.0;
        var tfc = TfcBridge.currentState(level);
        if (tfc.isEmpty()) return Optional.empty();
        int year = 12 * tfc.get().daysInMonth();
        long fromSpring = tfc.get().absDay() - (long) TfcBridge.springStartMonth() * tfc.get().daysInMonth();
        return Optional.of(new State("tfc", cyclePhase(fromSpring, dayFraction, year), year, tfc.get().season()));
    }

    private static Optional<State> readEcliptic(ServerLevel level) {
        if (!ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) return Optional.empty();
        double dayFraction = Math.floorMod(level.getDayTime(), 24000L) / 24000.0;
        var ecliptic = EclipticBridge.currentState(level);
        if (ecliptic.isEmpty() || ecliptic.get().season() == null) return Optional.empty();
        int year = 24 * ecliptic.get().termLength();
        return Optional.of(new State("ecliptic",
                cyclePhase(ecliptic.get().absDay(), dayFraction, year), year, ecliptic.get().season()));
    }

    private static Optional<State> readSerene(ServerLevel level) {
        if (!ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID) || CalendarCompat.isSereneApiStub()) {
            return Optional.empty();
        }
        var serene = SereneBridge.currentState(level);
        var phase = SereneBridge.phase(level);
        if (serene.isEmpty() || phase.isEmpty()) return Optional.empty();
        return Optional.of(new State("serene", phase.getAsDouble(), serene.get().daysPerCycle(), serene.get().season()));
    }

    @Nullable
    public static Season season(MinecraftServer server) {
        return current(server).map(State::season).orElse(null);
    }

    public static double cyclePhase(long day, double dayFraction, int yearDays) {
        if (yearDays <= 0) return 0;
        return (Math.floorMod(day, (long) yearDays) + Math.max(0, Math.min(1, dayFraction))) / yearDays;
    }
}
