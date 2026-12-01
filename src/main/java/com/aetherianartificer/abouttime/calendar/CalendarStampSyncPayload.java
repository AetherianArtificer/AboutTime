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
public record CalendarStampSyncPayload(List<CalendarStamp> stamps) implements CustomPacketPayload {
//?} else {
/*public record CalendarStampSyncPayload(List<CalendarStamp> stamps) {
*///?}

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "calendar_stamp_sync");

    //? if neoforge {
    public static final Type<CalendarStampSyncPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, CalendarStampSyncPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), CalendarStampSyncPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(stamps.size());
        for (CalendarStamp s : stamps) CalendarStamp.write(buf, s);
    }

    public static CalendarStampSyncPayload read(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<CalendarStamp> stamps = new ArrayList<>(size);
        for (int i = 0; i < size; i++) stamps.add(CalendarStamp.read(buf));
        return new CalendarStampSyncPayload(stamps);
    }
}
