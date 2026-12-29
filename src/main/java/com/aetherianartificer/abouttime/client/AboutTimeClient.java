package com.aetherianartificer.abouttime.client;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import com.aetherianartificer.abouttime.client.gui.calendar.StickerCatalog;
import com.aetherianartificer.abouttime.client.hud.AboutTimeHud;
import com.aetherianartificer.abouttime.client.render.block.CalendarBlockEntityRenderer;
import com.aetherianartificer.abouttime.client.render.block.CalendarDynamicBakedModel;
import com.aetherianartificer.abouttime.client.render.block.CalendarFrameTextures;
import com.aetherianartificer.abouttime.client.render.block.CalendarItemRenderer;
import com.aetherianartificer.abouttime.client.render.block.HourglassBlockEntityRenderer;
import com.aetherianartificer.abouttime.client.render.block.HourglassDynamicBakedModel;
import com.aetherianartificer.abouttime.client.render.block.HourglassItemRenderer;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.util.Map;
//? if neoforge {
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
//?} else if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
*///?}

public final class AboutTimeClient {
    private static final ResourceLocation CALENDAR_ID = DataPackLang.rl(AboutTime.MOD_ID, "calendar");
    private static final ResourceLocation HOURGLASS_ID = DataPackLang.rl(AboutTime.MOD_ID, "hourglass");

    private AboutTimeClient() {}

    //? if neoforge {
    @EventBusSubscriber(modid = AboutTime.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    //?} else if forge {
    /*@Mod.EventBusSubscriber(modid = AboutTime.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    *///?}
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(AboutTimeRegistry.CALENDAR_BE.get(), CalendarBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(AboutTimeRegistry.HOURGLASS_BE.get(), HourglassBlockEntityRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) rm -> {
                StickerCatalog.refresh();
                CalendarFrameTextures.clearCache();
            });
        }

        @SubscribeEvent
        public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
            CalendarFrameTextures.clearCache();
            CalendarItemRenderer.setInventoryBaseModel(null);
            HourglassItemRenderer.setInventoryBaseModel(null);
            //? if neoforge {
            Map<ModelResourceLocation, BakedModel> models = event.getModels();
            for (Map.Entry<ModelResourceLocation, BakedModel> entry : models.entrySet()) {
                ModelResourceLocation mrl = entry.getKey();
                boolean isInv = "inventory".equals(mrl.variant());
                if (CALENDAR_ID.equals(mrl.id())) {
                    CalendarDynamicBakedModel wrapped = new CalendarDynamicBakedModel(entry.getValue(), isInv);
                    entry.setValue(wrapped);
                    if (isInv) CalendarItemRenderer.setInventoryBaseModel(wrapped);
                } else if (HOURGLASS_ID.equals(mrl.id())) {
                    HourglassDynamicBakedModel wrapped = new HourglassDynamicBakedModel(entry.getValue(), isInv);
                    entry.setValue(wrapped);
                    if (isInv) HourglassItemRenderer.setInventoryBaseModel(wrapped);
                }
            }
            //?} else if forge {
            /*Map<ResourceLocation, BakedModel> models = event.getModels();
            for (Map.Entry<ResourceLocation, BakedModel> entry : models.entrySet()) {
                if (!(entry.getKey() instanceof ModelResourceLocation mrl)) continue;
                if (!AboutTime.MOD_ID.equals(mrl.getNamespace())) continue;
                boolean isInv = "inventory".equals(mrl.getVariant());
                if ("calendar".equals(mrl.getPath())) {
                    CalendarDynamicBakedModel wrapped = new CalendarDynamicBakedModel(entry.getValue(), isInv);
                    entry.setValue(wrapped);
                    if (isInv) CalendarItemRenderer.setInventoryBaseModel(wrapped);
                } else if ("hourglass".equals(mrl.getPath())) {
                    HourglassDynamicBakedModel wrapped = new HourglassDynamicBakedModel(entry.getValue(), isInv);
                    entry.setValue(wrapped);
                    if (isInv) HourglassItemRenderer.setInventoryBaseModel(wrapped);
                }
            }
            *///?}
        }

        //? if neoforge {
        @SubscribeEvent
        public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
            event.registerItem(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return CalendarItemRenderer.getInstance();
                }
            }, AboutTimeRegistry.CALENDAR_ITEM.get());
            event.registerItem(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return HourglassItemRenderer.getInstance();
                }
            }, AboutTimeRegistry.HOURGLASS_ITEM.get());
        }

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
            CalendarStickerClientStore.clear();
            CalendarMarkersClientStore.clear();
        }

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            VanillaClockEnhancer.appendTooltip(event.getItemStack(), event.getToolTip());
        }

        @SubscribeEvent
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            VanillaClockEnhancer.onRightClick(event.getEntity(), event.getLevel(), event.getItemStack());
        }
    }
}
