package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class CalendarTheme {
    static final ResourceLocation MAP_TEXTURE = DataPackLang.rl("minecraft", "textures/map/map_background.png");
    static final ResourceLocation PLANK_DARK = DataPackLang.rl("minecraft", "textures/block/dark_oak_planks.png");

    static final int MAP_TEX_SIZE = 64;
    static final int MAP_FRAME = 7;
    static final int WOOD_FRAME = 7;
    static final int INNER_PADDING = 8;
    static final int MONTH_SCALE = 2;
    static final int HEADER_H = 34;
    static final int WEEKDAY_H = 14;
    static final int FOOTER_H = 26;
    static final int CELL_SIZE = 32;
    static final int CELL_GAP = 2;
    static final int DAY_NUM_PAD = 3;
    static final int NAV_BTN_W = 18;
    static final int NAV_BTN_H = 18;
    static final int STAMP_SIZE = 16;

    static final int FRAME_SHADOW = 0xFF1A0F05;
    static final int FRAME_HIGHLIGHT = 0x40FFDEA0;
    static final int CELL_FILL = 0xFFF0DDA8;
    static final int CELL_BORDER = 0xFFB8985C;
    static final int CELL_HOVER = 0xFFFFF0C0;
    static final int CELL_OTHER_MONTH = 0xFFD8C28F;
    static final int TODAY_FILL = 0xFFFFB347;
    static final int TODAY_BORDER = 0xFF8C4A0E;
    static final int NAV_BG = 0xFFD8C28F;
    static final int NAV_BG_HOVER = 0xFFEEDDA8;
    static final int NAV_BORDER = 0xFF8B6F47;
    static final int TEXT_HEADER = 0xFF1F1305;
    static final int TEXT_WEEKDAY = 0xFF3A2410;
    static final int TEXT_DAY = 0xFF3A2410;
    static final int TEXT_DAY_DIM = 0xFF6E5430;
    static final int TEXT_TODAY = 0xFF1F1305;
    static final int TEXT_NAV = 0xFF3E2510;
    static final int DRAWER_TEXT = 0xFF3A2410;
    static final int SELECT_BORDER = 0xFF2D7DD2;
    static final int HOVER_GLOW = 0x40FFE680;

    private CalendarTheme() {}

    static void enableVirtualScissor(GuiGraphics g, float uiScale, int vx1, int vy1, int vx2, int vy2) {
        g.enableScissor(
                (int) Math.floor(vx1 * uiScale), (int) Math.floor(vy1 * uiScale),
                (int) Math.ceil(vx2 * uiScale), (int) Math.ceil(vy2 * uiScale));
    }

    static void tilePlank(GuiGraphics g, float uiScale, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        enableVirtualScissor(g, uiScale, x, y, x + w, y + h);
        for (int ty = 0; ty < h; ty += 16) {
            for (int tx = 0; tx < w; tx += 16) {
                g.blit(PLANK_DARK, x + tx, y + ty, 16, 16, 0f, 0f, 16, 16, 16, 16);
            }
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();
    }

    static void drawPlankBox(GuiGraphics g, float uiScale, int x, int y, int w, int h) {
        tilePlank(g, uiScale, x, y, w, h);
        g.fill(x - 1, y - 1, x + w + 1, y, FRAME_SHADOW);
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, FRAME_SHADOW);
        g.fill(x - 1, y, x, y + h, FRAME_SHADOW);
        g.fill(x + w, y, x + w + 1, y + h, FRAME_SHADOW);
        g.fill(x, y, x + w, y + 1, FRAME_HIGHLIGHT);
        g.fill(x, y, x + 1, y + h, FRAME_HIGHLIGHT);
    }

    static void nineSliceMap(GuiGraphics g, int x, int y, int w, int h) {
        int f = MAP_FRAME;
        int t = MAP_TEX_SIZE;
        int inner = t - 2 * f;
        int dw = w - 2 * f;
        int dh = h - 2 * f;
        blitMap(g, x, y, f, f, 0, 0, f, f);
        blitMap(g, x + w - f, y, f, f, t - f, 0, f, f);
        blitMap(g, x, y + h - f, f, f, 0, t - f, f, f);
        blitMap(g, x + w - f, y + h - f, f, f, t - f, t - f, f, f);
        blitMap(g, x + f, y, dw, f, f, 0, inner, f);
        blitMap(g, x + f, y + h - f, dw, f, f, t - f, inner, f);
        blitMap(g, x, y + f, f, dh, 0, f, f, inner);
        blitMap(g, x + w - f, y + f, f, dh, t - f, f, f, inner);
        blitMap(g, x + f, y + f, dw, dh, f, f, inner, inner);
    }

    private static void blitMap(GuiGraphics g, int x, int y, int dw, int dh, int u, int v, int sw, int sh) {
        g.blit(MAP_TEXTURE, x, y, dw, dh, (float) u, (float) v, sw, sh, MAP_TEX_SIZE, MAP_TEX_SIZE);
    }

    static void drawRectBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    static void drawParchmentButton(GuiGraphics g, Font font, int x, int y, int w, int h,
                                    String label, int mouseX, int mouseY, boolean active) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int bg = active ? TODAY_FILL : (hover ? NAV_BG_HOVER : NAV_BG);
        g.fill(x, y, x + w, y + h, bg);
        drawRectBorder(g, x, y, w, h, active ? TODAY_BORDER : NAV_BORDER);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - font.lineHeight) / 2 + 1, TEXT_NAV, false);
    }

    static void drawCentered(GuiGraphics g, Font font, String text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, false);
    }

    static void drawCentered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        drawCentered(g, font, text.getString(), cx, y, color);
    }
}
