package com.aetherianartificer.abouttime.api.v1.event;

import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import net.minecraft.server.MinecraftServer;

import java.util.List;

/** Fired on the server thread after one or more day boundaries pass; {@code kinds} is ordered finest-first. */
public record CalendarRolloverEvent(
        MinecraftServer server,
        List<Kind> kinds,
        CalendarSnapshot before,
        CalendarSnapshot after,
        int daysAdvanced,
        Cause cause
) implements AboutTimeEvent {

    public enum Kind {
        DAY("day"),
        WEEK("week"),
        MONTH("month"),
        SEASON("season"),
        YEAR("year");

        private final String id;
        Kind(String id) { this.id = id; }
        public String id() { return id; }
    }

    public enum Cause {
        NATURAL("natural"),
        SLEEP("sleep"),
        REAL_CLOCK_CATCHUP("real_clock_catchup"),
        ADMIN_SET("admin_set");

        private final String id;
        Cause(String id) { this.id = id; }
        public String id() { return id; }
    }
}
