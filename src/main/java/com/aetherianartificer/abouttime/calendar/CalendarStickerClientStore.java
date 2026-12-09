package com.aetherianartificer.abouttime.calendar;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class CalendarStickerClientStore {

    private static volatile List<CalendarSticker> stickers = List.of();

    private CalendarStickerClientStore() {}

    public static void setFrom(CalendarStickerSyncPayload payload) {
        stickers = List.copyOf(payload.stickers());
    }

    public static List<CalendarSticker> get() {
        return stickers;
    }

    @Nullable
    public static CalendarSticker byId(UUID id) {
        for (CalendarSticker s : stickers) {
            if (s.id().equals(id)) return s;
        }
        return null;
    }

    public static void clear() {
        stickers = List.of();
    }
}
