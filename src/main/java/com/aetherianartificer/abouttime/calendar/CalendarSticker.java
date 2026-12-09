package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public record CalendarSticker(
        UUID id,
        String textureId,
        String sourcePack,
        String caption,
        int year,
        int monthIndex,
        int dayOfMonth,
        float offX,
        float offY,
        UUID placedBy,
        boolean isPublic
) {
    public static void write(FriendlyByteBuf buf, CalendarSticker s) {
        buf.writeUUID(s.id);
        buf.writeUtf(s.textureId);
        buf.writeUtf(s.sourcePack);
        buf.writeUtf(s.caption);
        buf.writeVarInt(s.year);
        buf.writeVarInt(s.monthIndex);
        buf.writeVarInt(s.dayOfMonth);
        buf.writeFloat(s.offX);
        buf.writeFloat(s.offY);
        buf.writeUUID(s.placedBy);
        buf.writeBoolean(s.isPublic);
    }

    public static CalendarSticker read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String textureId = buf.readUtf();
        String sourcePack = buf.readUtf();
        String caption = buf.readUtf();
        int year = buf.readVarInt();
        int monthIndex = buf.readVarInt();
        int dayOfMonth = buf.readVarInt();
        float offX = buf.readFloat();
        float offY = buf.readFloat();
        UUID placedBy = buf.readUUID();
        boolean isPublic = buf.readBoolean();
        return new CalendarSticker(id, textureId, sourcePack, caption,
                year, monthIndex, dayOfMonth, offX, offY, placedBy, isPublic);
    }

    public CalendarSticker movedTo(int year, int monthIndex, int dayOfMonth, float offX, float offY) {
        return new CalendarSticker(id, textureId, sourcePack, caption,
                year, monthIndex, dayOfMonth, offX, offY, placedBy, isPublic);
    }

    public CalendarSticker withContent(String textureId, String sourcePack, String caption, boolean isPublic) {
        return new CalendarSticker(id, textureId, sourcePack, caption,
                year, monthIndex, dayOfMonth, offX, offY, placedBy, isPublic);
    }
}
