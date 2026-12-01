package com.aetherianartificer.abouttime.events;

import com.aetherianartificer.abouttime.calendar.ComponentSync;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public record CalendarMarker(
        String id,
        String sourceId,
        String category,
        String titleKey,
        String titleFallback,
        String descKey,
        String descFallback,
        String icon,
        int color,
        int year,
        int monthIndex,
        int dayOfMonth,
        boolean notifyOnRollover
) {
    public Component titleComponent() {
        return ComponentSync.reconstruct(titleKey, titleFallback);
    }

    public Component descriptionComponent() {
        return ComponentSync.reconstruct(descKey, descFallback);
    }

    public boolean hasDescription() {
        return (descKey != null && !descKey.isEmpty()) || (descFallback != null && !descFallback.isEmpty());
    }

    public static CalendarMarker fromComponents(String id, String sourceId, String category,
                                                Component title, Component description,
                                                String icon, int color,
                                                int year, int monthIndex, int dayOfMonth,
                                                boolean notifyOnRollover) {
        String[] tkf = ComponentSync.extract(title);
        String[] dkf = ComponentSync.extract(description);
        return new CalendarMarker(id, sourceId, category, tkf[0], tkf[1], dkf[0], dkf[1],
                icon == null ? "" : icon, color, year, monthIndex, dayOfMonth, notifyOnRollover);
    }

    public static void write(FriendlyByteBuf buf, CalendarMarker m) {
        buf.writeUtf(m.id);
        buf.writeUtf(m.sourceId);
        buf.writeUtf(m.category);
        buf.writeUtf(m.titleKey);
        buf.writeUtf(m.titleFallback);
        buf.writeUtf(m.descKey);
        buf.writeUtf(m.descFallback);
        buf.writeUtf(m.icon);
        buf.writeInt(m.color);
        buf.writeVarInt(m.year);
        buf.writeVarInt(m.monthIndex);
        buf.writeVarInt(m.dayOfMonth);
        buf.writeBoolean(m.notifyOnRollover);
    }

    public static CalendarMarker read(FriendlyByteBuf buf) {
        return new CalendarMarker(
                buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readUtf(), buf.readInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean()
        );
    }
}
