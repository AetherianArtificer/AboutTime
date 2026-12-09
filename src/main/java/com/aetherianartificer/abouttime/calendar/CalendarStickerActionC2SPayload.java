package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.network.FriendlyByteBuf;
//? if neoforge {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

//? if neoforge {
public record CalendarStickerActionC2SPayload(
        int action, UUID id, String textureId, String sourcePack, String caption,
        int year, int monthIndex, int dayOfMonth, float offX, float offY, boolean isPublic
) implements CustomPacketPayload {
//?} else {
/*public record CalendarStickerActionC2SPayload(
        int action, UUID id, String textureId, String sourcePack, String caption,
        int year, int monthIndex, int dayOfMonth, float offX, float offY, boolean isPublic
) {
*///?}

    public static final int ACTION_PLACE = 0;
    public static final int ACTION_MOVE = 1;
    public static final int ACTION_EDIT = 2;
    public static final int ACTION_REMOVE = 3;
    public static final UUID NIL = new UUID(0L, 0L);

    public static CalendarStickerActionC2SPayload place(String textureId, String sourcePack, String caption,
                                                        int year, int monthIndex, int dayOfMonth,
                                                        float offX, float offY, boolean isPublic) {
        return new CalendarStickerActionC2SPayload(ACTION_PLACE, NIL, textureId, sourcePack, caption,
                year, monthIndex, dayOfMonth, offX, offY, isPublic);
    }

    public static CalendarStickerActionC2SPayload move(UUID id, int year, int monthIndex, int dayOfMonth,
                                                       float offX, float offY) {
        return new CalendarStickerActionC2SPayload(ACTION_MOVE, id, "", "", "",
                year, monthIndex, dayOfMonth, offX, offY, false);
    }

    public static CalendarStickerActionC2SPayload edit(UUID id, String textureId, String sourcePack,
                                                       String caption, boolean isPublic) {
        return new CalendarStickerActionC2SPayload(ACTION_EDIT, id, textureId, sourcePack, caption,
                0, 0, 0, 0f, 0f, isPublic);
    }

    public static CalendarStickerActionC2SPayload remove(UUID id) {
        return new CalendarStickerActionC2SPayload(ACTION_REMOVE, id, "", "", "", 0, 0, 0, 0f, 0f, false);
    }

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "calendar_sticker_action");

    //? if neoforge {
    public static final Type<CalendarStickerActionC2SPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, CalendarStickerActionC2SPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), CalendarStickerActionC2SPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
        buf.writeUUID(id);
        buf.writeUtf(textureId);
        buf.writeUtf(sourcePack);
        buf.writeUtf(caption);
        buf.writeVarInt(year);
        buf.writeVarInt(monthIndex);
        buf.writeVarInt(dayOfMonth);
        buf.writeFloat(offX);
        buf.writeFloat(offY);
        buf.writeBoolean(isPublic);
    }

    public static CalendarStickerActionC2SPayload read(FriendlyByteBuf buf) {
        return new CalendarStickerActionC2SPayload(
                buf.readVarInt(), buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readFloat(), buf.readFloat(), buf.readBoolean()
        );
    }
}
