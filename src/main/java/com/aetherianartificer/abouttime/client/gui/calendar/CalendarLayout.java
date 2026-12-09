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

    static final int MAX_VISIBLE_ROWS = 6;
    static final int MAX_VISIBLE_COLS = 10;
    static final int SCROLLBAR_W = 5;
    static final int SCROLLBAR_GAP = 3;

    private static final int MAX_PANEL_W_MARGIN = 40;
    private static final int MAX_PANEL_H_MARGIN = 20;
    private static final float MIN_UI_SCALE = 0.4f;

    int panelX, panelY, panelW, panelH;
    int contentX, contentY, contentW, contentH;
    int gridOriginX;
    int phaseGutterW;
    int gridAreaW, gridAreaH;
    int fullGridW, fullGridH;
    int totalRows, visibleRows;
    float uiScale = 1f;
    double scrollX, maxScrollX;
    double scrollY, maxScrollY;
    List<CalendarDayRegistry.RowPhase> rowPhases = List.of();

    void relayout(int screenW, int screenH, Font font, @Nullable CalendarClientStore.Snapshot snap,
                  int viewYear, int viewMonth, int drawerReserve) {
        int dpw = snap != null ? Math.max(1, snap.daysPerWeek()) : 7;
        totalRows = computeRowCount(snap, viewYear, viewMonth);
        visibleRows = Math.min(totalRows, MAX_VISIBLE_ROWS);

        int startDow = 0;
        if (snap != null && !snap.months().isEmpty()) {
            List<MonthDef> ym = snap.monthsForYear(viewYear);
            if (!ym.isEmpty()) {
                int idx = Math.max(0, Math.min(viewMonth - 1, ym.size() - 1));
                startDow = startDayOfWeek(snap, viewYear, idx);
            }
        }
        rowPhases = snap != null
                ? CalendarDayRegistry.rowPhasesForMonth(snap, viewYear, viewMonth, totalRows, dpw, startDow)
                : List.of();

        phaseGutterW = 0;
        if (!rowPhases.isEmpty()) {
            int maxLbl = 0;
            for (CalendarDayRegistry.RowPhase rp : rowPhases) {
                maxLbl = Math.max(maxLbl, font.width(rp.shortLabel()));
            }
            phaseGutterW = Math.max(36, Math.min(82, maxLbl + 14));
        }

        int visibleCols = Math.min(dpw, MAX_VISIBLE_COLS);
        fullGridW = dpw * CalendarTheme.CELL_SIZE + (dpw - 1) * CalendarTheme.CELL_GAP;
        gridAreaW = visibleCols * CalendarTheme.CELL_SIZE + (visibleCols - 1) * CalendarTheme.CELL_GAP;
        fullGridH = totalRows * CalendarTheme.CELL_SIZE + (totalRows - 1) * CalendarTheme.CELL_GAP;
        gridAreaH = visibleRows * CalendarTheme.CELL_SIZE + (visibleRows - 1) * CalendarTheme.CELL_GAP;

        maxScrollX = Math.max(0, fullGridW - gridAreaW);
        maxScrollY = Math.max(0, fullGridH - gridAreaH);
        int scrollBarReserve = maxScrollY > 0 ? (SCROLLBAR_W + SCROLLBAR_GAP) : 0;

        int gridBlockW = phaseGutterW + gridAreaW + scrollBarReserve;
        contentW = gridBlockW;
        contentH = CalendarTheme.HEADER_H + CalendarTheme.WEEKDAY_H + gridAreaH + CalendarTheme.FOOTER_H;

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
        gridOriginX = contentX + Math.max(0, (contentW - gridBlockW) / 2);

        scrollX = Math.max(0, Math.min(scrollX, maxScrollX));
        scrollY = Math.max(0, Math.min(scrollY, maxScrollY));
    }

    int phaseGutterX() { return gridOriginX; }
    int gridX() { return gridOriginX + phaseGutterW; }
    int gridRight() { return gridX() + gridAreaW; }
    int scrollbarX() { return gridRight() + SCROLLBAR_GAP; }
    int gridTop() { return contentY + CalendarTheme.HEADER_H + CalendarTheme.WEEKDAY_H; }
    int gridBottom() { return gridTop() + gridAreaH; }
    int calRight() { return panelX + panelW + CalendarTheme.WOOD_FRAME; }
    int calTop() { return panelY - CalendarTheme.WOOD_FRAME; }
    int calBottom() { return panelY + panelH + CalendarTheme.WOOD_FRAME; }

    boolean isOverGrid(double vx, double vy) {
        return vx >= gridX() && vx < gridRight() && vy >= gridTop() && vy < gridBottom();
    }

    boolean isOverGridAreaOrGutter(double vx, double vy) {
        return vx >= gridOriginX && vx < contentX + contentW && vy >= gridTop() && vy < gridBottom();
    }

    boolean scrollGrid(double delta) {
        if (maxScrollY > 0) {
            scrollY = Math.max(0, Math.min(maxScrollY, scrollY - delta * (CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP)));
            return true;
        }
        if (maxScrollX > 0) {
            scrollX = Math.max(0, Math.min(maxScrollX, scrollX - delta * 18.0));
            return true;
        }
        return false;
    }

    void resetScroll() {
        scrollX = 0;
        scrollY = 0;
    }

    void scrollToDay(@Nullable CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, int day) {
        if (snap == null || maxScrollY <= 0) return;
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        if (day < 1 || day > yearMonths.get(idx).days()) return;
        int dpw = Math.max(1, snap.daysPerWeek());
        int row = (startDayOfWeek(snap, viewYear, idx) + day - 1) / dpw;
        int step = CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP;
        int topRel = row * step;
        int botRel = topRel + CalendarTheme.CELL_SIZE;
        if (topRel < scrollY) {
            scrollY = topRel;
        } else if (botRel > scrollY + gridAreaH) {
            scrollY = botRel - gridAreaH;
        }
        scrollY = Math.max(0, Math.min(maxScrollY, scrollY));
    }

    static int startDayOfWeek(CalendarClientStore.Snapshot snap, int displayYear, int monthIdxZeroBased) {
        int dpw = Math.max(1, snap.daysPerWeek());
        long startWorldDay = snap.worldDayAtYearStart(displayYear) + snap.daysBeforeMonth(displayYear, monthIdxZeroBased + 1);
        return (int) Math.floorMod(snap.dayOfWeek() + (startWorldDay - snap.worldDay()), (long) dpw);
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
        int step = CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP;
        int cellX = gridX() + col * step - (int) Math.round(scrollX);
        int cellY = gridTop() + row * step - (int) Math.round(scrollY);
        return new int[]{cellX, cellY};
    }

    int dayAtPoint(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, double vx, double vy) {
        if (!isOverGrid(vx, vy)) return -1;
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return -1;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        int dpw = Math.max(1, snap.daysPerWeek());
        int startDow = startDayOfWeek(snap, viewYear, idx);
        int step = CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP;
        int col = (int) Math.floor((vx - gridX() + scrollX) / step);
        int row = (int) Math.floor((vy - gridTop() + scrollY) / step);
        if (col < 0 || col >= dpw || row < 0) return -1;
        int day = row * dpw + col - startDow + 1;
        return (day >= 1 && day <= yearMonths.get(idx).days()) ? day : -1;
    }
}
