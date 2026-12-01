package com.aetherianartificer.abouttime.api.v1.event;

import com.aetherianartificer.abouttime.api.v1.model.CalendarSnapshot;
import net.minecraft.server.MinecraftServer;

public record CalendarChangedEvent(
        MinecraftServer server,
        CalendarSnapshot current,
        ChangeKind kind
) implements AboutTimeEvent {

    public enum ChangeKind {
        PROFILE("profile"),
        EPOCH("epoch"),
        DATE_RELABELED("date_relabeled"),
        TIME_MODE("time_mode");

        private final String id;
        ChangeKind(String id) { this.id = id; }
        public String id() { return id; }
    }
}
