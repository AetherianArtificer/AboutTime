package com.aetherianartificer.abouttime.time;

import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class DayLengthProviders {

    public record DayLength(String sourceId, long ticksPerDay, long dayTicks, long nightTicks, double timeScale) {
        public static final DayLength VANILLA = new DayLength("minecraft", 24000L, 12000L, 12000L, 1.0);
    }

    @FunctionalInterface
    public interface Provider {
        Optional<DayLength> read(Level level);
    }

    private record Entry(String id, int priority, Provider provider) {}

    private static final CopyOnWriteArrayList<Entry> PROVIDERS = new CopyOnWriteArrayList<>();

    private DayLengthProviders() {}

    public static void register(String id, int priority, Provider provider) {
        if (id == null || id.isBlank() || provider == null) return;
        PROVIDERS.removeIf(e -> e.id().equals(id));
        PROVIDERS.add(new Entry(id, priority, provider));
        PROVIDERS.sort(Comparator.comparingInt(Entry::priority).reversed().thenComparing(Entry::id));
    }

    public static void unregister(String id) {
        if (id != null) PROVIDERS.removeIf(e -> e.id().equals(id));
    }

    public static List<String> providerIds() {
        return PROVIDERS.stream().map(Entry::id).toList();
    }

    public static DayLength current(Level level) {
        if (level != null) {
            for (Entry entry : PROVIDERS) {
                try {
                    Optional<DayLength> result = entry.provider().read(level);
                    if (result != null && result.isPresent()) return result.get();
                } catch (Throwable ignored) {}
            }
        }
        return DayLength.VANILLA;
    }
}
