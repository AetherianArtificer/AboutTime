package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.network.FriendlyByteBuf;
//? if neoforge {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

//? if neoforge {
public record CalendarStickerSyncPayload(List<CalendarSticker> stickers) implements CustomPacketPayload {
//?} else {
/*public record CalendarStickerSyncPayload(List<CalendarSticker> stickers) {
*///?}

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "calendar_sticker_sync");

    //? if neoforge {
    public static final Type<CalendarStickerSyncPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, CalendarStickerSyncPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), CalendarStickerSyncPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(stickers.size());
        for (CalendarSticker s : stickers) CalendarSticker.write(buf, s);
    }

    public static CalendarStickerSyncPayload read(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<CalendarSticker> stickers = new ArrayList<>(size);
        for (int i = 0; i < size; i++) stickers.add(CalendarSticker.read(buf));
        return new CalendarStickerSyncPayload(stickers);
    }
}
