package com.aetherianartificer.abouttime.compat.jade;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.time.DayLengthProviders;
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
                DayLengthProviders.DayLength len = DayLengthProviders.current(level);
                long tod = Math.floorMod(level.getDayTime(), Math.max(1L, len.ticksPerDay()));
                long vanillaTod = (tod * 24000L) / Math.max(1L, len.ticksPerDay());
                String clock = DayPhase.formatClock(vanillaTod, AboutTimeConfig.isHud24HourClock());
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
        }

        @Override
        public ResourceLocation getUid() { return UID; }
    }
}
