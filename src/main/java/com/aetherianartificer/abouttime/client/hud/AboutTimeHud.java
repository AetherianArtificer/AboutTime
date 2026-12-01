package com.aetherianartificer.abouttime.client.hud;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.time.DayLengthProviders;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class AboutTimeHud {
    private static final int BG_COLOR = 0x901A1208;
    private static final int BORDER_COLOR = 0xCC8B6F47;
    private static final int TEXT_PRIMARY = 0xFFF5E6C8;
    private static final int TEXT_SECONDARY = 0xFFD8C28F;
    private static final int TEXT_EVENT = 0xFFFFD166;
    private static final int MARGIN = 6;
    private static final int PAD_X = 6;
    private static final int PAD_Y = 4;

    private AboutTimeHud() {}

    public static void render(GuiGraphics g) {
        AboutTimeConfig.HudMode mode = AboutTimeConfig.getHudMode();
        if (mode == AboutTimeConfig.HudMode.OFF) return;
        if (AboutTimeConfig.isHudAutoYield() && hasExternalHudMod()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options.hideGui || mc.level == null) return;
        //? if >=1.21 {
        if (mc.getDebugOverlay().showDebugScreen()) return;
        //?} else {
        /*if (mc.options.renderDebug) return;
        *///?}

        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;

        Level level = mc.level;
        Font font = mc.font;
        long raw = level.getDayTime();
        DayLengthProviders.DayLength len = DayLengthProviders.current(level);
        long tod = Math.floorMod(raw, Math.max(1L, len.ticksPerDay()));
        long vanillaTod = (tod * 24000L) / Math.max(1L, len.ticksPerDay());
        String clock = DayPhase.formatClock(vanillaTod, AboutTimeConfig.isHud24HourClock());

        List<Line> lines = new ArrayList<>();
        CalendarDateFormatter.Style style = (mode == AboutTimeConfig.HudMode.FULL && snap.hasWeekdays())
                ? CalendarDateFormatter.Style.WITH_WEEKDAY
                : CalendarDateFormatter.Style.MEDIUM;
        Component dateComp = CalendarDateFormatter.formatClient(snap, style,
                snap.year(), snap.monthIndex(), snap.dayOfMonth(), snap.dayOfWeek());

        if (mode == AboutTimeConfig.HudMode.COMPACT) {
            lines.add(new Line(dateComp.getString() + "  " + clock, TEXT_PRIMARY));
        } else {
            lines.add(new Line(dateComp.getString(), TEXT_PRIMARY));
            StringBuilder sub = new StringBuilder(clock);
            if (snap.hasSeason()) {
                sub.append("  \u2022  ").append(snap.seasonComponent().getString());
            }
            lines.add(new Line(sub.toString(), TEXT_SECONDARY));
            List<CalendarMarker> todayEvents = CalendarMarkersClientStore.forDay(
                    snap.year(), snap.monthIndex(), snap.dayOfMonth());
            if (!todayEvents.isEmpty()) {
                String label = todayEvents.get(0).titleComponent().getString();
                if (todayEvents.size() > 1) {
                    label = label + " (+" + (todayEvents.size() - 1) + ")";
                }
                lines.add(new Line("\u2605 " + label, TEXT_EVENT));
            }
        }

        int maxW = 0;
        for (Line l : lines) maxW = Math.max(maxW, font.width(l.text));
        int boxW = maxW + PAD_X * 2;
        int boxH = lines.size() * (font.lineHeight + 2) - 2 + PAD_Y * 2;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        AboutTimeConfig.HudPosition pos = AboutTimeConfig.getHudPosition();
        int x = (pos == AboutTimeConfig.HudPosition.TOP_RIGHT || pos == AboutTimeConfig.HudPosition.BOTTOM_RIGHT)
                ? sw - boxW - MARGIN : MARGIN;
        int y = (pos == AboutTimeConfig.HudPosition.BOTTOM_LEFT || pos == AboutTimeConfig.HudPosition.BOTTOM_RIGHT)
                ? sh - boxH - MARGIN : MARGIN;

        g.fill(x, y, x + boxW, y + boxH, BG_COLOR);
        g.fill(x, y, x + boxW, y + 1, BORDER_COLOR);
        g.fill(x, y + boxH - 1, x + boxW, y + boxH, BORDER_COLOR);
        g.fill(x, y, x + 1, y + boxH, BORDER_COLOR);
        g.fill(x + boxW - 1, y, x + boxW, y + boxH, BORDER_COLOR);

        int ty = y + PAD_Y;
        for (Line l : lines) {
            g.drawString(font, l.text, x + PAD_X, ty, l.color, true);
            ty += font.lineHeight + 2;
        }
    }

    private static boolean hasExternalHudMod() {
        return ModCompat.isLoaded("stardewhud") || ModCompat.isLoaded("timekeeper");
    }

    private record Line(String text, int color) {}
}
