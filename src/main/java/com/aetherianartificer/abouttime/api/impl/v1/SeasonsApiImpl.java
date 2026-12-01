package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.SeasonsApi;
import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.model.SeasonSnapshot;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.SeasonClock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

final class SeasonsApiImpl implements SeasonsApi {

    @Override
    public Optional<SeasonSnapshot> current(ServerLevel level) {
        try {
            return SeasonClock.current(level).map(s -> new SeasonSnapshot(
                    s.provider(),
                    s.season() == null ? "" : s.season().name().toLowerCase(Locale.ROOT),
                    s.phase(), s.yearDays()));
        } catch (Throwable t) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<SeasonSnapshot> current(MinecraftServer server) {
        return server == null ? Optional.empty() : current(server.overworld());
    }

    @Override
    public Optional<String> seasonId(MinecraftServer server) {
        return current(server).map(SeasonSnapshot::season).filter(s -> !s.isEmpty());
    }

    @Override
    public List<String> providerIds() {
        return SeasonClock.providerIds();
    }

    @Override
    public Subscription registerProvider(String sourceId, int priority,
                                         Function<ServerLevel, Optional<SeasonSnapshot>> provider) {
        if (sourceId == null || sourceId.isBlank() || provider == null) return () -> {};
        SeasonClock.registerProvider(sourceId, priority, level -> {
            Optional<SeasonSnapshot> opt = provider.apply(level);
            if (opt == null || opt.isEmpty()) return Optional.empty();
            SeasonSnapshot s = opt.get();
            Season parsed = null;
            if (s.season() != null && !s.season().isBlank()) {
                try { parsed = Season.valueOf(s.season().trim().toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ignored) {}
            }
            return Optional.of(new SeasonClock.State(s.provider(), s.phase(), s.yearDays(), parsed));
        });
        return () -> SeasonClock.unregisterProvider(sourceId);
    }
}
