package com.aetherianartificer.abouttime.item;

import com.aetherianartificer.abouttime.CalendarSyncService;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

import java.util.List;

public class PocketCalendarItem extends Item {
    public PocketCalendarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            com.aetherianartificer.abouttime.client.gui.calendar.CalendarScreenOpener.open();
        } else if (player instanceof ServerPlayer sp) {
            CalendarSyncService.showMarkers(sp, sp.serverLevel(), sp.blockPosition());
            AboutTimeAdvancements.onCalendarOpened(sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    //? if >=1.21 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        appendCalendarTooltip(tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        appendCalendarTooltip(tooltip);
    }
    *///?}

    private static void appendCalendarTooltip(List<Component> tooltip) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap != null) {
            CalendarDateFormatter.Style style = snap.hasWeekdays()
                    ? CalendarDateFormatter.Style.WITH_WEEKDAY
                    : CalendarDateFormatter.Style.MEDIUM;
            Component dateLine = CalendarDateFormatter.formatClient(snap, style,
                    snap.year(), snap.monthIndex(), snap.dayOfMonth(), snap.dayOfWeek());
            tooltip.add(dateLine.copy().withStyle(ChatFormatting.WHITE));
            if (snap.hasSeason()) {
                tooltip.add(snap.seasonComponent().copy().withStyle(ChatFormatting.GRAY));
            }
            List<CalendarMarker> events = CalendarMarkersClientStore.forDay(
                    snap.year(), snap.monthIndex(), snap.dayOfMonth());
            if (!events.isEmpty()) {
                tooltip.add(Component.literal("\u2605 ")
                        .append(events.get(0).titleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
        }
        tooltip.add(Component.translatable("item.abouttime.pocket_calendar.tooltip")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
