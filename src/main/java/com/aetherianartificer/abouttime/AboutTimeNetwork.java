package com.aetherianartificer.abouttime;

//? if forge {
/*import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStickerActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStickerServer;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSyncPayload;
import com.aetherianartificer.abouttime.calendar.CalendarSyncPayload;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.events.CalendarMarkersSyncPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardActionC2SPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class AboutTimeNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AboutTime.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    private AboutTimeNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(nextId++, CalendarSyncPayload.class,
                CalendarSyncPayload::write, CalendarSyncPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> CalendarClientStore.setFrom(msg));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, CalendarStickerSyncPayload.class,
                CalendarStickerSyncPayload::write, CalendarStickerSyncPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> CalendarStickerClientStore.setFrom(msg));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, CalendarMarkersSyncPayload.class,
                CalendarMarkersSyncPayload::write, CalendarMarkersSyncPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> CalendarMarkersClientStore.set(msg.markers()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, CalendarStickerActionC2SPayload.class,
                CalendarStickerActionC2SPayload::write, CalendarStickerActionC2SPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sp = ctx.getSender();
                        if (sp != null && CalendarStickerServer.apply(sp, msg)) {
                            AboutTime.broadcastStickersSync(sp.getServer());
                        }
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, ShiftBoardPayload.class,
                ShiftBoardPayload::write, ShiftBoardPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> com.aetherianartificer.abouttime.client.gui.shift.ShiftBoardScreen.receive(msg));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, ShiftBoardActionC2SPayload.class,
                ShiftBoardActionC2SPayload::write, ShiftBoardActionC2SPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sp = ctx.getSender();
                        if (sp != null) ShiftBoardServer.handle(sp, msg);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToPlayer(ServerPlayer player, Object payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public static void sendToServer(Object payload) {
        CHANNEL.sendToServer(payload);
    }
}
*///?} else {
public final class AboutTimeNetwork {
    private AboutTimeNetwork() {}
}
//?}
