package com.aetherianartificer.abouttime.item;

import com.aetherianartificer.abouttime.block.HourglassStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
//? if <1.21 {
/*import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
*///?}

public class HourglassBlockItem extends BlockItem {
    public HourglassBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    //? if >=1.21 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        addStyleTooltip(stack, tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        addStyleTooltip(stack, tooltip);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.aetherianartificer.abouttime.client.render.block.HourglassItemRenderer.getInstance();
            }
        });
    }
    *///?}

    private static void addStyleTooltip(ItemStack stack, List<Component> tooltip) {
        HourglassStyle style = HourglassStyle.getStyle(stack);
        if (!style.isDefaultMetal()) {
            tooltip.add(Component.translatable("item.abouttime.hourglass.frame",
                    HourglassStyle.displayName(style.metal())).withStyle(ChatFormatting.GRAY));
        }
        if (!style.isDefaultSand()) {
            tooltip.add(Component.translatable("item.abouttime.hourglass.sand",
                    HourglassStyle.displayName(style.sand())).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.abouttime.hourglass.hint")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
