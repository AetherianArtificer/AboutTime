package com.aetherianartificer.abouttime.client.render.block;

import com.aetherianartificer.abouttime.block.HourglassStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class HourglassItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static volatile HourglassItemRenderer instance;
    private static volatile @Nullable HourglassDynamicBakedModel inventoryBaseModel;

    private HourglassItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    public static HourglassItemRenderer getInstance() {
        HourglassItemRenderer current = instance;
        if (current == null) {
            current = new HourglassItemRenderer();
            instance = current;
        }
        return current;
    }

    public static void setInventoryBaseModel(@Nullable HourglassDynamicBakedModel model) {
        inventoryBaseModel = model;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffers, int packedLight, int packedOverlay) {
        HourglassDynamicBakedModel base = inventoryBaseModel;
        if (base == null) return;
        HourglassStyle style = HourglassStyle.getStyle(stack);
        BakedModel remapped = base.forStyle(style);
        VertexConsumer vc = ItemRenderer.getFoilBufferDirect(buffers, RenderType.cutout(), true, stack.hasFoil());
        Minecraft.getInstance().getItemRenderer().renderModelLists(
                remapped, stack, packedLight, packedOverlay, poseStack, vc);
        HourglassBlockEntityRenderer.renderItemSand(poseStack, buffers, style, packedLight, packedOverlay);
    }
}
