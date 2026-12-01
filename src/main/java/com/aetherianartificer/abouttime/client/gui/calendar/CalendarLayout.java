package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import net.minecraft.client.gui.Font;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class CalendarLayout {
    record HitRect(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final int MAX_PANEL_W_MARGIN = 40;
    private static final int MAX_PANEL_H_MARGIN = 20;
    private static final float MIN_UI_SCALE = 0.4f;

    int panelX, panelY, panelW, panelH;
    int contentX, contentY, contentW, contentH;
    float uiScale = 1f;
    double scrollX;
    double maxScrollX;

    void relayout(int screenW, int screenH, Font font, @Nullable CalendarClientStore.Snapshot snap,
                  int viewYear, int viewMonth, int drawerReserve) {
        int dpw = snap != null ? Math.max(1, snap.daysPerWeek()) : 7;
        int rows = computeRowCount(snap, viewYear, viewMonth);
        int gridW = dpw * CalendarTheme.CELL_SIZE + (dpw - 1) * CalendarTheme.CELL_GAP;
        int gridH = rows * CalendarTheme.CELL_SIZE + (rows - 1) * CalendarTheme.CELL_GAP;

        contentW = gridW;
        contentH = CalendarTheme.HEADER_H + CalendarTheme.WEEKDAY_H + gridH + CalendarTheme.FOOTER_H;

        int minHeaderW = 4 * CalendarTheme.NAV_BTN_W + 8 + font.width("MMMMMMMMMMMM") * CalendarTheme.MONTH_SCALE + 16;
        if (contentW < minHeaderW) contentW = minHeaderW;

        panelW = contentW + 2 * (CalendarTheme.MAP_FRAME + CalendarTheme.INNER_PADDING);
        panelH = contentH + 2 * (CalendarTheme.MAP_FRAME + CalendarTheme.INNER_PADDING);
        int totalW = panelW + 2 * CalendarTheme.WOOD_FRAME;
        int totalH = panelH + 2 * CalendarTheme.WOOD_FRAME;

        float scaleW = (screenW - MAX_PANEL_W_MARGIN) / (float) (totalW + 2 * drawerReserve);
        float scaleH = (screenH - MAX_PANEL_H_MARGIN) / (float) totalH;
        uiScale = Math.max(MIN_UI_SCALE, Math.min(1f, Math.min(scaleW, scaleH)));

        int scaledW = Math.round(totalW * uiScale);
        int scaledH = Math.round(totalH * uiScale);
        panelX = Math.round((screenW - scaledW) * 0.5f / uiScale) + CalendarTheme.WOOD_FRAME;
        panelY = Math.round((screenH - scaledH) * 0.5f / uiScale) + CalendarTheme.WOOD_FRAME;
        contentX = panelX + CalendarTheme.MAP_FRAME + CalendarTheme.INNER_PADDING;
        contentY = panelY + CalendarTheme.MAP_FRAME + CalendarTheme.INNER_PADDING;

        maxScrollX = Math.max(0, gridW - contentW);
        scrollX = Math.max(0, Math.min(scrollX, maxScrollX));
    }

    int gridTop() { return contentY + CalendarTheme.HEADER_H + CalendarTheme.WEEKDAY_H; }
    int gridBottom() { return contentY + contentH - CalendarTheme.FOOTER_H; }
    int calRight() { return panelX + panelW + CalendarTheme.WOOD_FRAME; }
    int calTop() { return panelY - CalendarTheme.WOOD_FRAME; }
    int calBottom() { return panelY + panelH + CalendarTheme.WOOD_FRAME; }

    boolean isOverGrid(double vx, double vy) {
        return vx >= contentX && vx < contentX + contentW && vy >= gridTop() && vy < gridBottom();
    }

    boolean scrollGrid(double delta) {
        if (maxScrollX <= 0) return false;
        scrollX = Math.max(0, Math.min(maxScrollX, scrollX - delta * 16.0));
        return true;
    }

    static int startDayOfWeek(CalendarClientStore.Snapshot snap, int displayYear, int monthIdxZeroBased) {
        int dpw = Math.max(1, snap.daysPerWeek());
        long startWorldDay = snap.worldDayAtYearStart(displayYear) + snap.daysBeforeMonth(displayYear, monthIdxZeroBased + 1);
        return (int) Math.floorMod(startWorldDay, (long) dpw);
    }

    private static int computeRowCount(@Nullable CalendarClientStore.Snapshot snap, int viewYear, int viewMonth) {
        if (snap == null || snap.months().isEmpty()) return 1;
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return 1;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        int dpw = Math.max(1, snap.daysPerWeek());
        int startDow = startDayOfWeek(snap, viewYear, idx);
        return Math.max(1, (startDow + yearMonths.get(idx).days() + dpw - 1) / dpw);
    }

    @Nullable
    int[] cellRoot(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, int day) {
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return null;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        if (day < 1 || day > yearMonths.get(idx).days()) return null;
        int dpw = Math.max(1, snap.daysPerWeek());
        int cellIndex = startDayOfWeek(snap, viewYear, idx) + day - 1;
        int col = cellIndex % dpw;
        int row = cellIndex / dpw;
        int cellX = contentX + col * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP) - (int) scrollX;
        int cellY = gridTop() + row * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP);
        return new int[]{cellX, cellY};
    }

    int dayAtPoint(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, double vx, double vy) {
        if (!isOverGrid(vx, vy)) return -1;
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return -1;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        int dpw = Math.max(1, snap.daysPerWeek());
        int startDow = startDayOfWeek(snap, viewYear, idx);
        int col = (int) Math.floor(vx - contentX + scrollX) / (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP);
        int row = (int) Math.floor(vy - gridTop()) / (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP);
        if (col < 0 || col >= dpw) return -1;
        int day = row * dpw + col - startDow + 1;
        return (day >= 1 && day <= yearMonths.get(idx).days()) ? day : -1;
    }
}
