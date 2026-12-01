package com.aetherianartificer.abouttime.client;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStampClientStore;
import com.aetherianartificer.abouttime.client.gui.calendar.StampCatalog;
import com.aetherianartificer.abouttime.client.hud.AboutTimeHud;
import com.aetherianartificer.abouttime.client.render.block.CalendarBlockEntityRenderer;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
//? if neoforge {
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
//?} else if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
*///?}

public final class AboutTimeClient {
    private AboutTimeClient() {}

    //? if neoforge {
    @EventBusSubscriber(modid = AboutTime.MOD_ID, value = Dist.CLIENT)
    //?} else if forge {
    /*@Mod.EventBusSubscriber(modid = AboutTime.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    *///?}
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(AboutTimeRegistry.CALENDAR_BE.get(), CalendarBlockEntityRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) rm -> StampCatalog.refresh());
        }

        //? if neoforge {
        @SubscribeEvent
        public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.HOTBAR, DataPackLang.rl(AboutTime.MOD_ID, "hud"),
                    (graphics, deltaTracker) -> AboutTimeHud.render(graphics));
        }
        //?} else if forge {
        /*@SubscribeEvent
        public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("abouttime_hud",
                    (gui, graphics, partialTick, width, height) -> AboutTimeHud.render(graphics));
        }
        *///?}
    }

    //? if neoforge {
    @EventBusSubscriber(modid = AboutTime.MOD_ID, value = Dist.CLIENT)
    //?} else if forge {
    /*@Mod.EventBusSubscriber(modid = AboutTime.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    *///?}
    public static final class GameEvents {
        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            CalendarClientStore.clear();
            CalendarStampClientStore.clear();
            CalendarMarkersClientStore.clear();
        }
    }
}
