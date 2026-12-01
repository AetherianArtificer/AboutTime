package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.DayTimeSnapshot;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.function.Function;

/** Day-length and time-of-day queries, plus read-only day-length provider registration (higher priority wins). */
public interface TimeApi {

    DayTimeSnapshot dayTime(Level level);

    String formatClock(Level level, boolean use24Hour);

    Subscription registerDayLengthProvider(String sourceId, int priority, Function<Level, Optional<DayTimeSnapshot>> provider);
}
