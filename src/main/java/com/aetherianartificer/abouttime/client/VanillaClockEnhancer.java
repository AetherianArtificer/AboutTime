package com.aetherianartificer.abouttime.client;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.time.DayLengthController;
import com.aetherianartificer.abouttime.time.DayPhase;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.LunarEvents;
import com.aetherianartificer.abouttime.time.MoonPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public final class VanillaClockEnhancer {
    private VanillaClockEnhancer() {}

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (!stack.is(Items.CLOCK)) return;
        Minecraft mc = Minecraft.getInstance();
        Level level = mc != null ? mc.level : null;
        if (level != null) {
            long tod = Math.floorMod(level.getDayTime(), 24000L);
            String clock = DayPhase.formatClock(tod, AboutTimeConfig.isHud24HourClock());
            DayPhase phase = DayPhase.fromTimeOfDay(tod);
            MoonPhase moon = MoonPhase.forLevel(level);
            tooltip.add(Component.literal(clock + " \u2022 ")
                    .append(Component.translatable(phase.translationKey()))
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(moon.displayName().copy().withStyle(ChatFormatting.GRAY));
            var lunar = LunarEvents.active(level);
            if (lunar.isPresent()) {
                LunarEvent ev = lunar.get();
                int rgb = ev.color() & 0x00FFFFFF;
                tooltip.add(Component.literal("\u263D ").append(ev.title()).withStyle(s -> s.withColor(rgb)));
            }
            tooltip.add(transitionComponent(level).copy().withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("abouttime.clock.tooltip")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    public static void onRightClick(Player player, Level level, ItemStack stack) {
        if (player == null || level == null || !level.isClientSide() || !stack.is(Items.CLOCK)) return;
        if (player.isShiftKeyDown()) {
            AboutTimeConfig.HudMode[] modes = AboutTimeConfig.HudMode.values();
            AboutTimeConfig.HudMode next = modes[(AboutTimeConfig.getHudMode().ordinal() + 1) % modes.length];
            AboutTimeConfig.setHudMode(next);
            player.displayClientMessage(Component.translatable("abouttime.clock.hud_toggled",
                    Component.translatable("abouttime.hud_mode." + next.name().toLowerCase(Locale.ROOT))), true);
        } else {
            player.displayClientMessage(buildReadout(level), true);
        }
    }

    private static Component buildReadout(Level level) {
        long tod = Math.floorMod(level.getDayTime(), 24000L);
        String clock = DayPhase.formatClock(tod, AboutTimeConfig.isHud24HourClock());
        DayPhase phase = DayPhase.fromTimeOfDay(tod);
        MoonPhase moon = MoonPhase.forLevel(level);
        var lunar = LunarEvents.active(level);
        Component moonPart = lunar.isPresent() ? lunar.get().title() : moon.displayName();
        return Component.literal(clock + " \u2022 ")
                .append(Component.translatable(phase.translationKey()))
                .append(Component.literal(" \u2022 "))
                .append(moonPart)
                .append(Component.literal(" \u2022 "))
                .append(transitionComponent(level));
    }

    private static Component transitionComponent(Level level) {
        int secs = DayLengthController.realSecondsUntilNextTransition(level);
        String duration = formatDuration(secs);
        String key = DayLengthController.isDaytime(level)
                ? "abouttime.clock.until_dusk"
                : "abouttime.clock.until_dawn";
        return Component.translatable(key, duration);
    }

    private static String formatDuration(int totalSeconds) {
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        if (mins <= 0) return secs + "s";
        return mins + "m " + String.format("%02ds", secs);
    }
}
