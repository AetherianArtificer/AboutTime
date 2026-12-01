package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStamp;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class CalendarGridRenderer {
    interface NavCallbacks {
        void shiftYear(int delta);
        void shiftMonth(int delta);
        void jumpToToday();
    }

    int hoverDay = -1;
    int hoverDow = -1;

    void resetHover() {
        hoverDay = -1;
        hoverDow = -1;
    }

    void renderFrame(GuiGraphics g, CalendarLayout layout) {
        CalendarTheme.drawPlankBox(g, layout.uiScale,
                layout.panelX - CalendarTheme.WOOD_FRAME, layout.panelY - CalendarTheme.WOOD_FRAME,
                layout.panelW + 2 * CalendarTheme.WOOD_FRAME, layout.panelH + 2 * CalendarTheme.WOOD_FRAME);
        CalendarTheme.nineSliceMap(g, layout.panelX, layout.panelY, layout.panelW, layout.panelH);
    }

    void renderHeader(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                      int viewYear, int viewMonth, int mouseX, int mouseY,
                      List<CalendarLayout.HitRect> hits, NavCallbacks nav) {
        Component monthName = monthNameFor(snap, viewYear, viewMonth - 1);
        int displayYear = viewYear;
        Component yearLabel = Component.empty();
        CalendarClientStore.EraResolved era = snap.resolveEra(viewYear);
        if (era != null) {
            displayYear = era.displayedYear();
            yearLabel = era.nameComponent();
        } else if (snap.hasYearSuffix()) {
            yearLabel = snap.yearSuffixComponent();
        }

        String suffix = yearLabel.getString();
        String yearStr = displayYear + (suffix.isEmpty() ? "" : " " + suffix);
        int yearY = layout.contentY + 2;
        CalendarTheme.drawCentered(g, font, yearStr, layout.contentX + layout.contentW / 2, yearY, CalendarTheme.TEXT_HEADER);

        String monthStr = monthName.getString();
        int monthScaledW = font.width(monthStr) * CalendarTheme.MONTH_SCALE;
        int monthScaledH = font.lineHeight * CalendarTheme.MONTH_SCALE;
        int monthX = layout.contentX + (layout.contentW - monthScaledW) / 2;
        int monthY = yearY + font.lineHeight + 2;
        g.pose().pushPose();
        g.pose().scale(CalendarTheme.MONTH_SCALE, CalendarTheme.MONTH_SCALE, 1.0f);
        g.drawString(font, monthStr, monthX / CalendarTheme.MONTH_SCALE, monthY / CalendarTheme.MONTH_SCALE,
                CalendarTheme.TEXT_HEADER, false);
        g.pose().popPose();

        int navY = monthY + monthScaledH - CalendarTheme.NAV_BTN_H;
        drawNav(g, font, layout.contentX, navY, "<<", mouseX, mouseY, hits, () -> nav.shiftYear(-1));
        drawNav(g, font, layout.contentX + CalendarTheme.NAV_BTN_W + 2, navY, "<", mouseX, mouseY, hits, () -> nav.shiftMonth(-1));
        drawNav(g, font, layout.contentX + layout.contentW - 2 * CalendarTheme.NAV_BTN_W - 2, navY, ">", mouseX, mouseY, hits, () -> nav.shiftMonth(1));
        drawNav(g, font, layout.contentX + layout.contentW - CalendarTheme.NAV_BTN_W, navY, ">>", mouseX, mouseY, hits, () -> nav.shiftYear(1));
    }

    void renderTodayButton(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                           int viewYear, int viewMonth, int mouseX, int mouseY,
                           List<CalendarLayout.HitRect> hits, NavCallbacks nav) {
        if (viewYear == snap.year() && viewMonth == snap.monthIndex()) return;
        String label = Component.translatableWithFallback("gui.abouttime.button.today", "Today").getString();
        int btnW = font.width(label) + 14;
        int btnH = CalendarTheme.NAV_BTN_H;
        int btnX = layout.contentX + layout.contentW - btnW;
        int gridBottom = layout.gridBottom();
        int parchmentBottom = layout.contentY + layout.contentH + CalendarTheme.INNER_PADDING;
        int btnY = gridBottom + ((parchmentBottom - gridBottom) - btnH) / 2;

        CalendarTheme.drawParchmentButton(g, font, btnX, btnY, btnW, btnH, label, mouseX, mouseY, false);
        hits.add(new CalendarLayout.HitRect(btnX, btnY, btnW, btnH, nav::jumpToToday));
    }

    void renderWeekdays(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap) {
        int dpw = Math.max(1, snap.daysPerWeek());
        int labelY = layout.contentY + CalendarTheme.HEADER_H;
        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.contentX, labelY, layout.contentX + layout.contentW, labelY + CalendarTheme.WEEKDAY_H);
        boolean named = snap.hasWeekdays() && snap.weekdays().size() == dpw;
        for (int col = 0; col < dpw; col++) {
            int cellX = layout.contentX + col * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP) - (int) layout.scrollX;
            String label = named ? snap.weekdays().get(col).shortComponent().getString() : Integer.toString(col + 1);
            CalendarTheme.drawCentered(g, font, label, cellX + CalendarTheme.CELL_SIZE / 2,
                    labelY + (CalendarTheme.WEEKDAY_H - font.lineHeight) / 2, CalendarTheme.TEXT_WEEKDAY);
        }
        g.disableScissor();
    }

    void renderCells(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                     int viewYear, int viewMonth, int mouseX, int mouseY) {
        int dpw = Math.max(1, snap.daysPerWeek());
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        int monthDays = yearMonths.get(idx).days();
        int startDow = CalendarLayout.startDayOfWeek(snap, viewYear, idx);

        int gridTop = layout.gridTop();
        int gridBottom = layout.gridBottom();
        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.contentX, gridTop, layout.contentX + layout.contentW, gridBottom);

        boolean isCurrentMonth = viewYear == snap.year() && viewMonth == snap.monthIndex();
        int todayDom = snap.dayOfMonth();

        for (int d = 1; d <= monthDays; d++) {
            int cellIndex = startDow + d - 1;
            int col = cellIndex % dpw;
            int row = cellIndex / dpw;
            int cellX = layout.contentX + col * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP) - (int) layout.scrollX;
            int cellY = gridTop + row * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP);

            boolean today = isCurrentMonth && d == todayDom;
            boolean inCell = mouseX >= cellX && mouseX < cellX + CalendarTheme.CELL_SIZE
                    && mouseY >= cellY && mouseY < cellY + CalendarTheme.CELL_SIZE
                    && mouseY >= gridTop && mouseY < gridBottom;
            if (inCell) { hoverDay = d; hoverDow = col; }

            int fill = today ? CalendarTheme.TODAY_FILL
                    : (inCell ? CalendarTheme.CELL_HOVER
                    : (isCurrentMonth ? CalendarTheme.CELL_FILL : CalendarTheme.CELL_OTHER_MONTH));
            int border = today ? CalendarTheme.TODAY_BORDER : CalendarTheme.CELL_BORDER;
            int textColor = today ? CalendarTheme.TEXT_TODAY
                    : (isCurrentMonth ? CalendarTheme.TEXT_DAY : CalendarTheme.TEXT_DAY_DIM);

            g.fill(cellX, cellY, cellX + CalendarTheme.CELL_SIZE, cellY + CalendarTheme.CELL_SIZE, fill);
            CalendarTheme.drawRectBorder(g, cellX, cellY, CalendarTheme.CELL_SIZE, CalendarTheme.CELL_SIZE, border);
            g.drawString(font, Integer.toString(d),
                    cellX + CalendarTheme.DAY_NUM_PAD, cellY + CalendarTheme.DAY_NUM_PAD, textColor, false);

            List<CalendarMarker> markers = CalendarMarkersClientStore.forDay(viewYear, viewMonth, d);
            int pipCount = Math.min(4, markers.size());
            int pipY = cellY + CalendarTheme.CELL_SIZE - CalendarTheme.DAY_NUM_PAD - 5;
            for (int mi = 0; mi < pipCount; mi++) {
                int pipX = cellX + CalendarTheme.DAY_NUM_PAD + mi * 7;
                int pipColor = markers.get(mi).color() | 0xFF000000;
                g.fill(pipX - 1, pipY - 1, pipX + 6, pipY + 6, 0xCC2A1A0A);
                g.fill(pipX, pipY, pipX + 5, pipY + 5, pipColor);
            }
        }
        g.disableScissor();
    }

    void renderHoverTooltip(GuiGraphics g, Font font, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, @Nullable CalendarStamp hoverStamp,
                            int mouseX, int mouseY) {
        if (hoverStamp != null) {
            List<Component> lines = new ArrayList<>();
            String cap = hoverStamp.caption();
            if (cap != null && !cap.isBlank()) {
                lines.add(Component.literal(cap));
            } else {
                lines.add(Component.translatable("gui.abouttime.stamp.no_caption").withStyle(ChatFormatting.GRAY));
            }
            if (!StampCatalog.hasTexture(hoverStamp.textureId())) {
                String pack = hoverStamp.sourcePack();
                Component missing = (pack != null && !pack.isBlank())
                        ? Component.translatable("gui.abouttime.stamp.missing_art_from", pack)
                        : Component.translatable("gui.abouttime.stamp.missing_art");
                lines.add(missing.copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            return;
        }
        if (hoverDay < 0) return;

        List<Component> lines = new ArrayList<>();
        Component monthName = monthNameFor(snap, viewYear, viewMonth - 1);
        int displayYear = viewYear;
        Component yearLabel = Component.empty();
        CalendarClientStore.EraResolved era = snap.resolveEra(viewYear);
        if (era != null) {
            displayYear = era.displayedYear();
            yearLabel = era.nameComponent();
        } else if (snap.hasYearSuffix()) {
            yearLabel = snap.yearSuffixComponent();
        }
        String weekday = (snap.hasWeekdays() && hoverDow >= 0 && hoverDow < snap.weekdays().size())
                ? snap.weekdays().get(hoverDow).longComponent().getString() : "";
        String suffix = yearLabel.getString();
        String header = (weekday.isEmpty() ? "" : weekday + ", ")
                + monthName.getString() + " " + hoverDay + ", " + displayYear
                + (suffix.isEmpty() ? "" : " " + suffix);
        lines.add(Component.literal(header));

        for (CalendarMarker m : CalendarMarkersClientStore.forDay(viewYear, viewMonth, hoverDay)) {
            int rgb = m.color() & 0x00FFFFFF;
            lines.add(Component.literal("\u25CF ").withStyle(s -> s.withColor(rgb))
                    .append(m.titleComponent().copy().withStyle(ChatFormatting.WHITE)));
            if (m.hasDescription()) {
                lines.add(Component.literal("  ").append(m.descriptionComponent().copy().withStyle(ChatFormatting.GRAY)));
            }
        }
        g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    }

    private static void drawNav(GuiGraphics g, Font font, int x, int y, String glyph,
                                int mouseX, int mouseY, List<CalendarLayout.HitRect> hits, Runnable action) {
        CalendarTheme.drawParchmentButton(g, font, x, y, CalendarTheme.NAV_BTN_W, CalendarTheme.NAV_BTN_H,
                glyph, mouseX, mouseY, false);
        hits.add(new CalendarLayout.HitRect(x, y, CalendarTheme.NAV_BTN_W, CalendarTheme.NAV_BTN_H, action));
    }

    private static Component monthNameFor(CalendarClientStore.Snapshot snap, int viewYear, int idx) {
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (idx < 0 || idx >= yearMonths.size()) return Component.literal("?");
        return yearMonths.get(idx).commonName();
    }
}
