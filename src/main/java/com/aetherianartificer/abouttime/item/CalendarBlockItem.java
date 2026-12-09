package com.aetherianartificer.abouttime.item;

import com.aetherianartificer.abouttime.block.CalendarDisplayLayout;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
//? if <1.21 {
/*import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
*///?}

public class CalendarBlockItem extends BlockItem {
    public CalendarBlockItem(Block block, Properties properties) {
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
                return com.aetherianartificer.abouttime.client.render.block.CalendarItemRenderer.getInstance();
            }
        });
    }
    *///?}

    private static void addStyleTooltip(ItemStack stack, List<Component> tooltip) {
        CalendarStyle style = CalendarFrames.getStyle(stack);
        if (!CalendarFrames.isDefault(style.frame())) {
            tooltip.add(Component.translatable("item.abouttime.calendar.frame", CalendarFrames.displayName(style.frame()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (style.paper() != CalendarPaper.PARCHMENT) {
            tooltip.add(Component.translatable("item.abouttime.calendar.paper", style.paper().displayName())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (style.bannerColor() != DyeColor.RED) {
            tooltip.add(Component.translatable("item.abouttime.calendar.banner",
                    Component.translatable("color.minecraft." + style.bannerColor().getName()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (style.layout() != CalendarDisplayLayout.CLASSIC) {
            tooltip.add(Component.translatable("item.abouttime.calendar.layout", style.layout().displayName())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (style.glowing()) {
            tooltip.add(Component.translatable("item.abouttime.calendar.glowing").withStyle(ChatFormatting.AQUA));
        }
        if (style.goldInk()) {
            tooltip.add(Component.translatable("item.abouttime.calendar.gold_ink").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.abouttime.calendar.reframe_hint")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
