package com.aetherianartificer.abouttime.compat.jade;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.block.DateDetectorBlock;
import com.aetherianartificer.abouttime.block.HourglassBlock;
import com.aetherianartificer.abouttime.block.HourglassBlockEntity;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.List;

@WailaPlugin
public class AboutTimeJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(CalendarBlockProvider.INSTANCE, CalendarBlock.class);
        registration.registerBlockComponent(DateDetectorProvider.INSTANCE, DateDetectorBlock.class);
        registration.registerBlockComponent(HourglassProvider.INSTANCE, HourglassBlock.class);
    }

    private enum CalendarBlockProvider implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = DataPackLang.rl(AboutTime.MOD_ID, "calendar_info");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CalendarClientStore.Snapshot snap = CalendarClientStore.get();
            if (snap == null) return;

            CalendarDateFormatter.Style style = snap.hasWeekdays()
                    ? CalendarDateFormatter.Style.WITH_WEEKDAY
                    : CalendarDateFormatter.Style.MEDIUM;
            Component dateLine = CalendarDateFormatter.formatClient(snap, style,
                    snap.year(), snap.monthIndex(), snap.dayOfMonth(), snap.dayOfWeek());
            tooltip.add(dateLine.copy().withStyle(ChatFormatting.WHITE));

            Level level = accessor.getLevel();
            if (level != null) {
                long tod = Math.floorMod(level.getDayTime(), 24000L);
                String clock = DayPhase.formatClock(tod, AboutTimeConfig.isHud24HourClock());
                if (snap.hasSeason()) {
                    tooltip.add(Component.literal(clock + " \u2022 ")
                            .append(snap.seasonComponent())
                            .withStyle(ChatFormatting.GRAY));
                } else {
                    tooltip.add(Component.literal(clock).withStyle(ChatFormatting.GRAY));
                }
            } else if (snap.hasSeason()) {
                tooltip.add(snap.seasonComponent().copy().withStyle(ChatFormatting.GRAY));
            }

            List<CalendarMarker> todayMarkers = CalendarMarkersClientStore.forDay(
                    snap.year(), snap.monthIndex(), snap.dayOfMonth());
            int shown = Math.min(3, todayMarkers.size());
            for (int i = 0; i < shown; i++) {
                CalendarMarker m = todayMarkers.get(i);
                int rgb = m.color() & 0x00FFFFFF;
                tooltip.add(Component.literal("\u25CF ")
                        .withStyle(s -> s.withColor(rgb))
                        .append(m.titleComponent().copy().withStyle(ChatFormatting.GOLD)));
            }
            if (todayMarkers.size() > shown) {
                tooltip.add(Component.translatableWithFallback(
                        "abouttime.jade.more_events", "+%s more events", todayMarkers.size() - shown)
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            if (accessor.getBlockEntity() instanceof CalendarBlockEntity cbe && cbe.dust() >= 0.25f) {
                tooltip.add(Component.translatableWithFallback(
                        "abouttime.jade.calendar_dusty", "Dusty (wipe with a cloth or sponge)")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        }

        @Override
        public ResourceLocation getUid() { return UID; }
    }

    private enum DateDetectorProvider implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = DataPackLang.rl(AboutTime.MOD_ID, "date_detector_info");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var state = accessor.getBlockState();
            if (!state.hasProperty(DateDetectorBlock.MODE) || !state.hasProperty(DateDetectorBlock.POWER)) return;
            DateDetectorBlock.Mode mode = state.getValue(DateDetectorBlock.MODE);
            int power = state.getValue(DateDetectorBlock.POWER);
            tooltip.add(Component.translatable("abouttime.jade.date_detector.mode", mode.displayName())
                    .withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.translatable("abouttime.jade.date_detector.power", power)
                    .withStyle(power > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() { return UID; }
    }

    private enum HourglassProvider implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = DataPackLang.rl(AboutTime.MOD_ID, "hourglass_info");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var state = accessor.getBlockState();
            if (!state.hasProperty(HourglassBlock.RUNNING) || !state.hasProperty(HourglassBlock.POWERED)) return;
            boolean running = state.getValue(HourglassBlock.RUNNING);
            boolean powered = state.getValue(HourglassBlock.POWERED);
            if (accessor.getBlockEntity() instanceof HourglassBlockEntity be) {
                tooltip.add(Component.translatable("abouttime.jade.hourglass.duration", be.presetLabel())
                        .withStyle(ChatFormatting.WHITE));
                if (be.redstoneMode() == HourglassBlockEntity.RedstoneMode.COUNTER) {
                    tooltip.add(Component.translatable("abouttime.jade.hourglass.counter", be.flipCount())
                            .withStyle(be.flipCount() > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
                }
                if (running && !powered && be.remainingTicks() > 0) {
                    String secs = String.format(java.util.Locale.ROOT, "%.1fs", be.remainingTicks() / 20.0);
                    tooltip.add(Component.translatable("abouttime.jade.hourglass.remaining", secs)
                            .withStyle(ChatFormatting.GREEN));
                    return;
                }
            }
            String key = powered ? "abouttime.jade.hourglass.done"
                    : (running ? "abouttime.jade.hourglass.running" : "abouttime.jade.hourglass.idle");
            tooltip.add(Component.translatable(key)
                    .withStyle(powered ? ChatFormatting.GOLD : (running ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
        }

        @Override
        public ResourceLocation getUid() { return UID; }
    }
}
