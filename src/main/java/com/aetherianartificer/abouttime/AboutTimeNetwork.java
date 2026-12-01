package com.aetherianartificer.abouttime;

//? if forge {
/*import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStampActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStampClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStampServer;
import com.aetherianartificer.abouttime.calendar.CalendarStampSyncPayload;
import com.aetherianartificer.abouttime.calendar.CalendarSyncPayload;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.events.CalendarMarkersSyncPayload;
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

        CHANNEL.registerMessage(nextId++, CalendarStampSyncPayload.class,
                CalendarStampSyncPayload::write, CalendarStampSyncPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> CalendarStampClientStore.setFrom(msg));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, CalendarMarkersSyncPayload.class,
                CalendarMarkersSyncPayload::write, CalendarMarkersSyncPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> CalendarMarkersClientStore.set(msg.markers()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, CalendarStampActionC2SPayload.class,
                CalendarStampActionC2SPayload::write, CalendarStampActionC2SPayload::read,
                (msg, ctxSup) -> {
                    var ctx = ctxSup.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sp = ctx.getSender();
                        if (sp != null && CalendarStampServer.apply(sp, msg)) {
                            AboutTime.broadcastStampsSync(sp.getServer());
                        }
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
