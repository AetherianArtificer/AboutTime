package com.aetherianartificer.abouttime.client.hud;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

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

    private static volatile @Nullable Boolean externalHudPresent;

    private static @Nullable CalendarClientStore.Snapshot cachedSnap;
    private static long cachedMarkersRev = -1L;
    private static int cachedMinuteBucket = -1;
    private static @Nullable AboutTimeConfig.HudMode cachedMode;
    private static boolean cached24h;
    private static @Nullable Font cachedFont;
    private static Line[] cachedLines = new Line[0];
    private static int cachedBoxW;
    private static int cachedBoxH;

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
        long tod = Math.floorMod(level.getDayTime(), 24000L);
        // Clock string displays whole in-game minutes (1440 minutes per 24000 ticks)
        int minuteBucket = (int) ((tod * 1440L) / 24000L);
        boolean use24h = AboutTimeConfig.isHud24HourClock();
        long markersRev = CalendarMarkersClientStore.revision();

        if (cachedSnap != snap
                || cachedMarkersRev != markersRev
                || cachedMinuteBucket != minuteBucket
                || cachedMode != mode
                || cached24h != use24h
                || cachedFont != font) {
            rebuildCache(snap, tod, mode, use24h, font);
            cachedSnap = snap;
            cachedMarkersRev = markersRev;
            cachedMinuteBucket = minuteBucket;
            cachedMode = mode;
            cached24h = use24h;
            cachedFont = font;
        }

        Line[] lines = cachedLines;
        int boxW = cachedBoxW;
        int boxH = cachedBoxH;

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
        int lineStep = font.lineHeight + 2;
        for (int i = 0; i < lines.length; i++) {
            Line l = lines[i];
            g.drawString(font, l.text, x + PAD_X, ty, l.color, true);
            ty += lineStep;
        }
    }

    private static void rebuildCache(CalendarClientStore.Snapshot snap, long tod,
                                     AboutTimeConfig.HudMode mode, boolean use24h, Font font) {
        String clock = DayPhase.formatClock(tod, use24h);
        List<Line> list = new ArrayList<>(3);
        CalendarDateFormatter.Style style = (mode == AboutTimeConfig.HudMode.FULL && snap.hasWeekdays())
                ? CalendarDateFormatter.Style.WITH_WEEKDAY
                : CalendarDateFormatter.Style.MEDIUM;
        Component dateComp = CalendarDateFormatter.formatClient(snap, style,
                snap.year(), snap.monthIndex(), snap.dayOfMonth(), snap.dayOfWeek());

        if (mode == AboutTimeConfig.HudMode.COMPACT) {
            list.add(new Line(dateComp.getString() + "  " + clock, TEXT_PRIMARY));
        } else {
            list.add(new Line(dateComp.getString(), TEXT_PRIMARY));
            StringBuilder sub = new StringBuilder(clock);
            if (snap.hasSeason()) {
                sub.append("  \u2022  ").append(snap.seasonComponent().getString());
            }
            list.add(new Line(sub.toString(), TEXT_SECONDARY));
            List<CalendarMarker> todayEvents = CalendarMarkersClientStore.forDay(
                    snap.year(), snap.monthIndex(), snap.dayOfMonth());
            if (!todayEvents.isEmpty()) {
                String label = todayEvents.get(0).titleComponent().getString();
                if (todayEvents.size() > 1) {
                    label = label + " (+" + (todayEvents.size() - 1) + ")";
                }
                list.add(new Line("\u2605 " + label, TEXT_EVENT));
            }
        }

        int maxW = 0;
        for (Line l : list) maxW = Math.max(maxW, font.width(l.text));
        cachedLines = list.toArray(new Line[0]);
        cachedBoxW = maxW + PAD_X * 2;
        cachedBoxH = cachedLines.length * (font.lineHeight + 2) - 2 + PAD_Y * 2;
    }

    private static boolean hasExternalHudMod() {
        Boolean cached = externalHudPresent;
        if (cached == null) {
            cached = ModCompat.isLoaded("stardewhud") || ModCompat.isLoaded("timekeeper");
            externalHudPresent = cached;
        }
        return cached;
    }

    private record Line(String text, int color) {}
}
