package com.aetherianartificer.abouttime;

import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.api.impl.v1.AboutTimeApiV1Impl;
import com.aetherianartificer.abouttime.block.ShiftBoardBlock;
import com.aetherianartificer.abouttime.calendar.AgeableCatchup;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarProfileJsonLoader;
import com.aetherianartificer.abouttime.calendar.CalendarStickerActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStickerServer;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSyncPayload;
import com.aetherianartificer.abouttime.calendar.CalendarSyncPayload;
import com.aetherianartificer.abouttime.calendar.DynamicProfileSources;
import com.aetherianartificer.abouttime.calendar.WorldCalendarTicker;
import com.aetherianartificer.abouttime.commands.CalendarCommands;
import com.aetherianartificer.abouttime.compat.calendar.bridge.EclipticProfileSource;
import com.aetherianartificer.abouttime.compat.calendar.bridge.SereneProfileSource;
import com.aetherianartificer.abouttime.compat.calendar.bridge.TfcProfileSource;
import com.aetherianartificer.abouttime.compat.colony.TownsteadBridge;
import com.aetherianartificer.abouttime.compat.colony.VillagerBirthdays;
import com.aetherianartificer.abouttime.compat.mess.BitOfAMessBridge;
import com.aetherianartificer.abouttime.compat.moon.MoonCompatBridge;
import com.aetherianartificer.abouttime.compat.pheno.PhenoBridge;
import com.aetherianartificer.abouttime.compat.time.TimeControlBridge;
import com.aetherianartificer.abouttime.time.DayLengthController;
import com.aetherianartificer.abouttime.events.CalendarEventJsonLoader;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.events.CalendarMarkersSyncPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardActionC2SPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardServer;
import com.aetherianartificer.abouttime.shift.VillagerShifts;
import com.aetherianartificer.abouttime.switchboard.AboutTimeStage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
//?} else if forge {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
*///?}

@Mod(AboutTime.MOD_ID)
public class AboutTime {
    public static final String MOD_ID = "abouttime";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    //? if neoforge {
    public AboutTime(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, AboutTimeConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, AboutTimeConfig.CLIENT_SPEC);
        AboutTimeStage.register();
        AboutTimeRegistry.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onRegisterPayloads);

        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(this::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.abouttime.block.CalendarBlock::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(this::onEntityLeave);
        NeoForge.EVENT_BUS.addListener(this::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
    }
    //?} else if forge {
    /*public AboutTime() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, AboutTimeConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, AboutTimeConfig.CLIENT_SPEC);
        AboutTimeStage.register();
        AboutTimeRegistry.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(AboutTimeRegistry::onRegister);

        MinecraftForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(this::onEntityJoin);
        MinecraftForge.EVENT_BUS.addListener(com.aetherianartificer.abouttime.block.CalendarBlock::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(this::onEntityLeave);
        MinecraftForge.EVENT_BUS.addListener(this::onBlockBreak);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(AboutTimeRegistry::onMissingMappings);
    }
    *///?}

    private void onCommonSetup(FMLCommonSetupEvent event) {
        AboutTimeApiV1Impl.install();
        DynamicProfileSources.register(new TfcProfileSource());
        DynamicProfileSources.register(new SereneProfileSource());
        DynamicProfileSources.register(new EclipticProfileSource());
        SereneProfileSource.registerMarkers();
        EclipticProfileSource.registerMarkers();
        VillagerBirthdays.register();
        TownsteadBridge.tryRegister();
        TimeControlBridge.registerAll();
        DayLengthController.register();
        MoonCompatBridge.registerAll();
        PhenoBridge.tryRegister();
        BitOfAMessBridge.tryRegister();
        //? if forge {
        /*AboutTimeNetwork.register();
        *///?}
    }

    //? if neoforge {
    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(MOD_ID).versioned("1");
        registrar.playToClient(CalendarSyncPayload.TYPE, CalendarSyncPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> CalendarClientStore.setFrom(p)));
        registrar.playToClient(CalendarStickerSyncPayload.TYPE, CalendarStickerSyncPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> CalendarStickerClientStore.setFrom(p)));
        registrar.playToClient(CalendarMarkersSyncPayload.TYPE, CalendarMarkersSyncPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> CalendarMarkersClientStore.set(p.markers())));
        registrar.playToServer(CalendarStickerActionC2SPayload.TYPE, CalendarStickerActionC2SPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp && CalendarStickerServer.apply(sp, p)) {
                        CalendarSyncService.broadcastStickers(sp.getServer());
                    }
                }));
        registrar.playToClient(ShiftBoardPayload.TYPE, ShiftBoardPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> com.aetherianartificer.abouttime.client.gui.shift.ShiftBoardScreen.receive(p)));
        registrar.playToServer(ShiftBoardActionC2SPayload.TYPE, ShiftBoardActionC2SPayload.STREAM_CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ShiftBoardServer.handle(sp, p);
                }));
    }
    //?}

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new CalendarProfileJsonLoader());
        event.addListener(new CalendarEventJsonLoader());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        CalendarCommands.register(event.getDispatcher(), event.getBuildContext());
    }

    //? if neoforge {
    private void onServerTick(ServerTickEvent.Post event) {
        DayLengthController.tick(event.getServer());
        WorldCalendarTicker.tick(event.getServer());
        VillagerShifts.tick(event.getServer());
        ShiftBoardServer.tick(event.getServer());
        CalendarSyncService.tick(event.getServer());
    }
    //?} else if forge {
    /*private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DayLengthController.tick(event.getServer());
            WorldCalendarTicker.tick(event.getServer());
            VillagerShifts.tick(event.getServer());
            ShiftBoardServer.tick(event.getServer());
            CalendarSyncService.tick(event.getServer());
        }
    }
    *///?}

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            CalendarSyncService.syncPlayer(sp);
            AboutTimeAdvancements.onPlayerLogin(sp, sp.getServer());
            BitOfAMessBridge.onPlayerLogin(sp);
        }
    }

    private void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        MinecraftServer server = event.getLevel().getServer();
        if (server == null) return;
        AgeableCatchup.onEntityJoin(event.getEntity(), server);
        VillagerBirthdays.onEntityJoin(event.getEntity(), server);
    }

    private void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        VillagerShifts.onEntityLeave(event.getEntity());
        VillagerBirthdays.onEntityLeave(event.getEntity());
    }

    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof ShiftBoardBlock && event.getLevel() instanceof ServerLevel level
                && !ShiftBoardServer.mayBreak(event.getPlayer(), level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        VillagerBirthdays.onServerStopping(event.getServer());
        CalendarSyncService.resetSessionState();
        DayLengthController.resetSessionState();
        WorldCalendarTicker.resetSessionState();
        AboutTimeAdvancements.resetSessionState();
        BitOfAMessBridge.resetSessionState();
        com.aetherianartificer.abouttime.block.DateDetectorBlock.invalidateCache();
        com.aetherianartificer.abouttime.time.LunarEvents.invalidateCache();
    }

    public static void broadcastCalendarSync(MinecraftServer server) { CalendarSyncService.broadcastCalendar(server); }
    public static void broadcastStickersSync(MinecraftServer server) { CalendarSyncService.broadcastStickers(server); }
    public static void broadcastMarkersSync(MinecraftServer server) { CalendarSyncService.broadcastMarkers(server); }
}
