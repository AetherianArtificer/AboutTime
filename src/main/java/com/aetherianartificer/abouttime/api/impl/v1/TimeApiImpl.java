package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.TimeApi;
import com.aetherianartificer.abouttime.api.v1.model.DayTimeSnapshot;
import com.aetherianartificer.abouttime.time.DayLengthProviders;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Function;

final class TimeApiImpl implements TimeApi {

    @Override
    public DayTimeSnapshot dayTime(Level level) {
        try {
            if (level == null) return DayTimeSnapshot.DEFAULT;
            long raw = level.getDayTime();
            DayLengthProviders.DayLength len = DayLengthProviders.current(level);
            long ticksPerDay = Math.max(1L, len.ticksPerDay());
            long tod = Math.floorMod(raw, ticksPerDay);
            double frac = (double) tod / (double) ticksPerDay;
            DayPhase phase = DayPhase.fromTimeOfDay((tod * 24000L) / ticksPerDay);
            return new DayTimeSnapshot(raw, tod, ticksPerDay, len.dayTicks(), len.nightTicks(),
                    len.timeScale(), frac, phase.id(), len.sourceId());
        } catch (Throwable t) {
            return DayTimeSnapshot.DEFAULT;
        }
    }

    @Override
    public String formatClock(Level level, boolean use24Hour) {
        try {
            if (level == null) return "";
            return DayPhase.formatClock((long) (dayTime(level).dayFraction() * 24000.0), use24Hour);
        } catch (Throwable t) {
            return "";
        }
    }

    @Override
    public Subscription registerDayLengthProvider(String sourceId, int priority,
                                                  Function<Level, Optional<DayTimeSnapshot>> provider) {
        if (sourceId == null || sourceId.isBlank() || provider == null) return () -> {};
        DayLengthProviders.register(sourceId, priority, level -> {
            Optional<DayTimeSnapshot> snap = provider.apply(level);
            return snap == null ? Optional.empty() : snap.map(s -> new DayLengthProviders.DayLength(
                    s.sourceId(), s.ticksPerDay(), s.dayTicks(), s.nightTicks(), s.timeScale()));
        });
        return () -> DayLengthProviders.unregister(sourceId);
    }
}
