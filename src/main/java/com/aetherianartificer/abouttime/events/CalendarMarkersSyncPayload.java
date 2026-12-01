package com.aetherianartificer.abouttime.events;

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
public record CalendarMarkersSyncPayload(List<CalendarMarker> markers) implements CustomPacketPayload {
//?} else {
/*public record CalendarMarkersSyncPayload(List<CalendarMarker> markers) {
*///?}

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "calendar_markers_sync");

    //? if neoforge {
    public static final Type<CalendarMarkersSyncPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, CalendarMarkersSyncPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), CalendarMarkersSyncPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(markers.size());
        for (CalendarMarker m : markers) CalendarMarker.write(buf, m);
    }

    public static CalendarMarkersSyncPayload read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<CalendarMarker> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(CalendarMarker.read(buf));
        return new CalendarMarkersSyncPayload(list);
    }
}
