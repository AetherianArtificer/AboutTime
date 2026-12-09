package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CalendarItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static volatile CalendarItemRenderer instance;
    private static volatile @Nullable CalendarDynamicBakedModel inventoryBaseModel;

    private CalendarItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    public static CalendarItemRenderer getInstance() {
        CalendarItemRenderer current = instance;
        if (current == null) {
            current = new CalendarItemRenderer();
            instance = current;
        }
        return current;
    }

    public static void setInventoryBaseModel(@Nullable CalendarDynamicBakedModel model) {
        inventoryBaseModel = model;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffers, int packedLight, int packedOverlay) {
        CalendarDynamicBakedModel base = inventoryBaseModel;
        if (base == null) return;
        BakedModel remapped = base.forStyle(CalendarFrames.getStyle(stack));
        VertexConsumer vc = ItemRenderer.getFoilBufferDirect(buffers, RenderType.cutout(), true, stack.hasFoil());
        Minecraft.getInstance().getItemRenderer().renderModelLists(
                remapped, stack, packedLight, packedOverlay, poseStack, vc);
    }
}
