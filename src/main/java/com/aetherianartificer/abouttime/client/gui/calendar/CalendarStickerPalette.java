package com.aetherianartificer.abouttime.client.gui.calendar;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

final class CalendarStickerPalette {
    private static final int THUMB = 28;
    private static final int THUMB_GAP = 6;

    private record ThumbHit(int x, int y, int w, int h, int index) {}

    private int scroll = 0;
    private int contentH = 0;
    private int viewH = 0;
    int hoverIndex = -1;
    private final List<ThumbHit> hits = new ArrayList<>();

    void resetFrame() {
        hits.clear();
        hoverIndex = -1;
    }

    void clearHits() {
        hits.clear();
    }

    void scrollBy(int delta) {
        scroll = clampScroll(scroll - delta);
    }

    int hitTest(double vmx, double vmy) {
        for (ThumbHit t : hits) {
            if (vmx >= t.x() && vmx < t.x() + t.w() && vmy >= t.y() && vmy < t.y() + t.h()) {
                return t.index();
            }
        }
        return -1;
    }

    void render(GuiGraphics g, float uiScale, List<StickerCatalog.Entry> list,
                int innerLeft, int innerWidth, int top, int bottom, int highlight, int mx, int my) {
        int cols = Math.max(1, (innerWidth + THUMB_GAP) / (THUMB + THUMB_GAP));
        viewH = Math.max(0, bottom - top);
        contentH = ((list.size() + cols - 1) / cols) * (THUMB + THUMB_GAP);
        scroll = clampScroll(scroll);

        int gridW = cols * THUMB + (cols - 1) * THUMB_GAP;
        int startX = innerLeft + Math.max(0, (innerWidth - gridW) / 2);

        var paper = CalendarTheme.paper();
        CalendarTheme.enableVirtualScissor(g, uiScale, innerLeft, top, innerLeft + innerWidth, bottom);
        for (int i = 0; i < list.size(); i++) {
            int tx = startX + (i % cols) * (THUMB + THUMB_GAP);
            int ty = top + (i / cols) * (THUMB + THUMB_GAP) - scroll;
            if (ty + THUMB <= top || ty >= bottom) continue;
            boolean sel = i == highlight;
            boolean hov = mx >= tx && mx < tx + THUMB && my >= Math.max(ty, top) && my < Math.min(ty + THUMB, bottom);
            g.fill(tx, ty, tx + THUMB, ty + THUMB,
                    sel ? paper.guiTodayFill : (hov ? paper.guiCellHover : paper.guiCellFill));
            CalendarTheme.drawRectBorder(g, tx, ty, THUMB, THUMB, sel ? paper.guiTodayBorder : paper.guiCellBorder);
            int isz = THUMB - 10;
            g.blit(list.get(i).texture(), tx + 5, ty + 5, isz, isz, 0f, 0f, isz, isz, isz, isz);
            if (hov) hoverIndex = i;
            hits.add(new ThumbHit(tx, ty, THUMB, THUMB, i));
        }
        g.disableScissor();

        int maxScroll = Math.max(0, contentH - viewH);
        if (maxScroll > 0) {
            int trackX = innerLeft + innerWidth + 2;
            int thumbH = Math.max(12, viewH * viewH / contentH);
            int thumbY = top + (viewH - thumbH) * scroll / maxScroll;
            g.fill(trackX, top, trackX + 2, bottom, 0x40000000);
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, paper.guiNavBorder);
        }
    }

    static int indexOf(String textureId) {
        List<StickerCatalog.Entry> list = StickerCatalog.list();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).textureId().equals(textureId)) return i;
        }
        return -1;
    }

    private int clampScroll(int v) {
        int max = Math.max(0, contentH - viewH);
        return Math.max(0, Math.min(v, max));
    }
}
