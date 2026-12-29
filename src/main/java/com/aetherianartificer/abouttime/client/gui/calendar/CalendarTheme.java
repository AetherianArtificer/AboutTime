package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.client.render.block.CalendarFrameTextures;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.time.MoonPhase;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class CalendarTheme {
    static final ResourceLocation MOON_PHASES = DataPackLang.rl("abouttime", "textures/gui/moon_phases.png");
    private static final ResourceLocation PAPER_PARCHMENT = DataPackLang.rl("abouttime", "textures/gui/paper_parchment.png");
    private static final ResourceLocation PAPER_LINEN = DataPackLang.rl("abouttime", "textures/gui/paper_linen.png");
    private static final ResourceLocation PAPER_AGED = DataPackLang.rl("abouttime", "textures/gui/paper_aged.png");
    private static final ResourceLocation PAPER_CHALKBOARD = DataPackLang.rl("abouttime", "textures/gui/paper_chalkboard.png");
    private static final ResourceLocation PAPER_BLUEPRINT = DataPackLang.rl("abouttime", "textures/gui/paper_blueprint.png");
    private static final ResourceLocation PAPER_BOTANICAL = DataPackLang.rl("abouttime", "textures/gui/paper_botanical.png");
    private static final ResourceLocation PAPER_FESTIVE = DataPackLang.rl("abouttime", "textures/gui/paper_festive.png");
    private static ResourceLocation activeFrameBlock = CalendarFrames.DEFAULT_FRAME;
    private static CalendarPaper activePaper = CalendarPaper.PARCHMENT;

    static void setActiveFrame(@org.jetbrains.annotations.Nullable ResourceLocation frameBlockId) {
        activeFrameBlock = frameBlockId != null ? frameBlockId : CalendarFrames.DEFAULT_FRAME;
    }

    public static void setActiveStyle(@org.jetbrains.annotations.Nullable CalendarStyle style) {
        CalendarStyle s = style != null ? style : CalendarStyle.DEFAULT;
        activeFrameBlock = s.frame();
        activePaper = s.paper();
    }

    public static CalendarPaper paper() {
        return activePaper;
    }

    static final int MAP_TEX_SIZE = 64;
    static final int MAP_FRAME = 7;
    public static final int WOOD_FRAME = 7;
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
    static final int STICKER_SIZE = 16;

    static final int FRAME_SHADOW = 0xFF1A0F05;
    static final int FRAME_HIGHLIGHT = 0x40FFDEA0;
    static final int DRAWER_TEXT = 0xFF3A2410;
    static final int TEXT_DAY = 0xFF3A2410;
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
        CalendarFrameTextures.ResolvedTexture tex = CalendarFrameTextures.resolve(activeFrameBlock);
        enableVirtualScissor(g, uiScale, x, y, x + w, y + h);
        if (tex.tintRgb() != -1) {
            float r = ((tex.tintRgb() >>> 16) & 0xFF) / 255f;
            float gg = ((tex.tintRgb() >>> 8) & 0xFF) / 255f;
            float b = (tex.tintRgb() & 0xFF) / 255f;
            RenderSystem.setShaderColor(r, gg, b, 1f);
        }
        for (int ty = 0; ty < h; ty += 16) {
            for (int tx = 0; tx < w; tx += 16) {
                g.blit(x + tx, y + ty, 0, 16, 16, tex.sprite());
            }
        }
        if (tex.tintRgb() != -1) {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();
    }

    public static void drawPlankBox(GuiGraphics g, float uiScale, int x, int y, int w, int h) {
        tilePlank(g, uiScale, x, y, w, h);
        g.fill(x - 1, y - 1, x + w + 1, y, FRAME_SHADOW);
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, FRAME_SHADOW);
        g.fill(x - 1, y, x, y + h, FRAME_SHADOW);
        g.fill(x + w, y, x + w + 1, y + h, FRAME_SHADOW);
        g.fill(x, y, x + w, y + 1, FRAME_HIGHLIGHT);
        g.fill(x, y, x + 1, y + h, FRAME_HIGHLIGHT);
    }

    private static ResourceLocation paperTexture(CalendarPaper paper) {
        return switch (paper) {
            case PARCHMENT -> PAPER_PARCHMENT;
            case LINEN -> PAPER_LINEN;
            case AGED -> PAPER_AGED;
            case CHALKBOARD -> PAPER_CHALKBOARD;
            case BLUEPRINT -> PAPER_BLUEPRINT;
            case BOTANICAL -> PAPER_BOTANICAL;
            case FESTIVE -> PAPER_FESTIVE;
        };
    }

    public static void drawPaperSurface(GuiGraphics g, float uiScale, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        ResourceLocation tex = paperTexture(activePaper);
        enableVirtualScissor(g, uiScale, x, y, x + w, y + h);
        for (int ty = 0; ty < h; ty += 64) {
            for (int tx = 0; tx < w; tx += 64) {
                g.blit(tex, x + tx, y + ty, 64, 64, 0f, 0f, 64, 64, 64, 64);
            }
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();

        // Soft recessed shadow cast by the wooden/metal frame onto the paper
        g.fill(x, y, x + w, y + 2, 0x2E000000);
        g.fill(x, y + 2, x + w, y + 3, 0x14000000);
        g.fill(x, y, x + 2, y + h, 0x2A000000);
        g.fill(x + 2, y, x + 3, y + h, 0x12000000);
        g.fill(x, y + h - 1, x + w, y + h, 0x1A000000);
        g.fill(x + w - 1, y, x + w, y + h, 0x1A000000);

        // Crisp paper edge + delicate inner margin rule
        drawRectBorder(g, x, y, w, h, activePaper.guiBgBorder);
        int marginColor = (activePaper.guiBgBorder & 0x00FFFFFF) | (activePaper.isDarkSurface() ? 0x66000000 : 0x55000000);
        drawRectBorder(g, x + 3, y + 3, w - 6, h - 6, marginColor);

        if (activePaper == CalendarPaper.BLUEPRINT) {
            int minorGrid = 0x1475B6FF;
            int majorGrid = 0x2E75B6FF;
            for (int gx = x + 8; gx < x + w - 4; gx += 8) {
                boolean major = ((gx - x) % 32) == 0;
                g.fill(gx, y + 4, gx + 1, y + h - 4, major ? majorGrid : minorGrid);
            }
            for (int gy = y + 8; gy < y + h - 4; gy += 8) {
                boolean major = ((gy - y) % 32) == 0;
                g.fill(x + 4, gy, x + w - 4, gy + 1, major ? majorGrid : minorGrid);
            }
            // Technical drafting corner ticks
            int tick = 0x88A8D4FF;
            drawCornerFlourish(g, x + 4, y + 4, w - 8, h - 8, tick);
        } else if (activePaper == CalendarPaper.BOTANICAL) {
            drawBotanicalCorner(g, x + 5, y + 5, 1, 1);
            drawBotanicalCorner(g, x + w - 6, y + 5, -1, 1);
            drawBotanicalCorner(g, x + 5, y + h - 6, 1, -1);
            drawBotanicalCorner(g, x + w - 6, y + h - 6, -1, -1);
        } else if (activePaper == CalendarPaper.FESTIVE) {
            drawRectBorder(g, x + 5, y + 5, w - 10, h - 10, 0x99E0B854);
            drawFestiveGarland(g, x, y, w, h, true);
        } else if (activePaper == CalendarPaper.PARCHMENT || activePaper == CalendarPaper.AGED) {
            int flourish = (activePaper.guiBgBorder & 0x00FFFFFF) | 0x99000000;
            drawCornerFlourish(g, x + 4, y + 4, w - 8, h - 8, flourish);
        } else if (activePaper == CalendarPaper.CHALKBOARD) {
            drawRectBorder(g, x + 5, y + 5, w - 10, h - 10, 0x28E6EAF0);
        }

        // Classic Dec 24-26 holiday Easter egg: drape festive holly garlands, snowflakes & twinkling lights onto any paper
        if (activePaper != CalendarPaper.FESTIVE && CalendarClientStore.isFestiveHoliday()) {
            drawFestiveGarland(g, x, y, w, h, true);
        }
    }

    private static void drawFestiveGarland(GuiGraphics g, int x, int y, int w, int h, boolean withHeaderSnowflakes) {
        // 1. Lush 4-corner holly & berry clusters (clearly legible at any GUI scale)
        drawFestiveCorner(g, x + 5, y + 5, 1, 1);
        drawFestiveCorner(g, x + w - 6, y + 5, -1, 1);
        drawFestiveCorner(g, x + 5, y + h - 6, 1, -1);
        drawFestiveCorner(g, x + w - 6, y + h - 6, -1, -1);

        // 2. Crisp 5x5 pixel snowflakes flanking the top header (skips narrow sticker drawer < 180px)
        if (withHeaderSnowflakes && w >= 180) {
            int snowColor = activePaper.isDarkSurface() ? 0xCCE2F4FF : 0xCC6BA8CC;
            drawSnowflake(g, x + 22, y + 18, snowColor);
            drawSnowflake(g, x + w - 23, y + 18, snowColor);
        }
    }

    private static void drawFestiveCorner(GuiGraphics g, int cx, int cy, int dx, int dy) {
        int berry = 0xFFD9262B;
        int berryDark = 0xFF961419;
        int berryHi = 0xFFFF9890;
        int leafDark = 0xFF1B522B;
        int leafMid = 0xFF2F7D42;
        int leafBright = 0xFF54A860;

        // Horizontal holly leaf fanning inward along top/bottom edge (8px long, 3px serrated)
        for (int i = 2; i <= 9; i++) {
            int px = cx + dx * i;
            g.fill(px, cy, px + 1, cy + 1, (i % 2 == 0) ? leafDark : leafMid);
            if (i <= 7) g.fill(px, cy + dy, px + 1, cy + dy + 1, (i % 2 == 0) ? leafMid : leafBright);
            if (i >= 3 && i <= 6 && (i % 2 == 1)) {
                g.fill(px, cy + dy * 2, px + 1, cy + dy * 2 + 1, leafDark);
            }
        }
        // Vertical holly leaf fanning inward along left/right edge
        for (int i = 2; i <= 9; i++) {
            int py = cy + dy * i;
            g.fill(cx, py, cx + 1, py + 1, (i % 2 == 0) ? leafDark : leafMid);
            if (i <= 7) g.fill(cx + dx, py, cx + dx + 1, py + 1, (i % 2 == 0) ? leafMid : leafBright);
            if (i >= 3 && i <= 6 && (i % 2 == 1)) {
                g.fill(cx + dx * 2, py, cx + dx * 2 + 1, py + 1, leafDark);
            }
        }
        // Diagonal inner leaf sprig
        g.fill(cx + dx * 3, cy + dy * 3, cx + dx * 3 + 1, cy + dy * 3 + 1, leafMid);
        g.fill(cx + dx * 4, cy + dy * 4, cx + dx * 4 + 1, cy + dy * 4 + 1, leafBright);

        // Chunky 3-berry crimson cluster right in the corner
        drawBerry(g, cx, cy, dx, dy, berry, berryDark, berryHi);
        drawBerry(g, cx + dx * 2, cy + dy, dx, dy, berry, berryDark, berryHi);
        drawBerry(g, cx + dx, cy + dy * 2, dx, dy, berry, berryDark, berryHi);
    }

    private static void drawBerry(GuiGraphics g, int x, int y, int dx, int dy, int mid, int dark, int hi) {
        int x0 = Math.min(x, x + dx);
        int y0 = Math.min(y, y + dy);
        g.fill(x0, y0, x0 + 2, y0 + 2, mid);
        g.fill(x0 + 1, y0 + 1, x0 + 2, y0 + 2, dark);
        g.fill(x0, y0, x0 + 1, y0 + 1, hi);
    }

    private static void drawSnowflake(GuiGraphics g, int cx, int cy, int color) {
        g.fill(cx - 2, cy, cx + 3, cy + 1, color);
        g.fill(cx, cy - 2, cx + 1, cy + 3, color);
        g.fill(cx - 1, cy - 1, cx, cy, color);
        g.fill(cx + 1, cy - 1, cx + 2, cy, color);
        g.fill(cx - 1, cy + 1, cx, cy + 2, color);
        g.fill(cx + 1, cy + 1, cx + 2, cy + 2, color);
        g.fill(cx, cy, cx + 1, cy + 1, 0xEEFFFFFF);
    }

    /** Subtle snow cap resting cleanly along the top inner lip of a holiday date cell. */
    static void drawCellSnowCap(GuiGraphics g, int cellX, int cellY, int sz) {
        g.fill(cellX + 1, cellY + 1, cellX + sz - 1, cellY + 2, 0xDDF6FBFF);
    }

    /** Crisp 11x13 pixel-art decorated Christmas tree for December 24. */
    static void drawMiniChristmasTree(GuiGraphics g, int cx, int topY) {
        int starOuter = 0xFFFFD43B;
        int starCore  = 0xFFFFF8C4;
        int pineDark  = 0xFF154723;
        int pineMid   = 0xFF267038;
        int pineHi    = 0xFF42A154;
        int ornRed    = 0xFFE8333A;
        int ornGold   = 0xFFFFDA47;
        int trunkDark = 0xFF5A361C;
        int trunkMid  = 0xFF7D4E2B;

        // Glowing gold star topper
        g.fill(cx, topY, cx + 1, topY + 3, starOuter);
        g.fill(cx - 1, topY + 1, cx + 2, topY + 2, starOuter);
        g.fill(cx, topY + 1, cx + 1, topY + 2, starCore);

        // Tier 1 (top bough)
        g.fill(cx - 1, topY + 3, cx + 2, topY + 4, pineMid);
        g.fill(cx, topY + 3, cx + 1, topY + 4, pineHi);
        g.fill(cx - 2, topY + 4, cx + 3, topY + 5, pineDark);
        g.fill(cx - 1, topY + 4, cx + 2, topY + 5, pineMid);
        g.fill(cx + 1, topY + 4, cx + 2, topY + 5, ornRed);

        // Tier 2 (mid bough)
        g.fill(cx - 1, topY + 5, cx + 2, topY + 6, pineHi);
        g.fill(cx - 3, topY + 6, cx + 4, topY + 7, pineDark);
        g.fill(cx - 2, topY + 6, cx + 3, topY + 7, pineMid);
        g.fill(cx - 1, topY + 6, cx, topY + 7, ornGold);
        g.fill(cx - 4, topY + 7, cx + 5, topY + 8, pineDark);
        g.fill(cx - 3, topY + 7, cx + 4, topY + 8, pineMid);
        g.fill(cx - 2, topY + 7, cx - 1, topY + 8, ornRed);
        g.fill(cx + 2, topY + 7, cx + 3, topY + 8, ornGold);

        // Tier 3 (lower bough)
        g.fill(cx - 2, topY + 8, cx + 3, topY + 9, pineHi);
        g.fill(cx - 4, topY + 9, cx + 5, topY + 10, pineDark);
        g.fill(cx - 3, topY + 9, cx + 4, topY + 10, pineMid);
        g.fill(cx, topY + 9, cx + 1, topY + 10, ornGold);
        g.fill(cx - 5, topY + 10, cx + 6, topY + 11, pineDark);
        g.fill(cx - 4, topY + 10, cx + 5, topY + 11, pineMid);
        g.fill(cx - 3, topY + 10, cx - 2, topY + 11, ornRed);
        g.fill(cx + 3, topY + 10, cx + 4, topY + 11, ornRed);

        // Trunk + subtle ground shadow
        g.fill(cx - 1, topY + 11, cx + 2, topY + 13, trunkDark);
        g.fill(cx, topY + 11, cx + 1, topY + 13, trunkMid);
        g.fill(cx - 3, topY + 13, cx + 4, topY + 14, 0x33000000);
    }

    /** Crisp 12x13 pixel-art wrapped gift box with gold ribbon and bow for December 25. */
    static void drawWrappedGift(GuiGraphics g, int cx, int topY, boolean greenBox) {
        int border = greenBox ? 0xFF0E4520 : 0xFF781218;
        int main   = greenBox ? 0xFF1F7D3E : 0xFFC9282E;
        int lid    = greenBox ? 0xFF33A356 : 0xFFE34248;
        int ribHi  = 0xFFFFF1A3;
        int ribMid = 0xFFFFD242;
        int ribSh  = 0xFFC9921A;

        // Subtle shadow beneath gift
        g.fill(cx - 5, topY + 12, cx + 5, topY + 13, 0x38000000);

        // Gold bow loops on top
        g.fill(cx - 4, topY, cx - 1, topY + 3, ribMid);
        g.fill(cx - 3, topY + 1, cx - 2, topY + 2, ribSh);
        g.fill(cx - 3, topY, cx - 2, topY + 1, ribHi);

        g.fill(cx + 1, topY, cx + 4, topY + 3, ribMid);
        g.fill(cx + 2, topY + 1, cx + 3, topY + 2, ribSh);
        g.fill(cx + 2, topY, cx + 3, topY + 1, ribHi);

        g.fill(cx - 1, topY + 1, cx + 1, topY + 3, ribHi);

        // Overhanging lid
        g.fill(cx - 6, topY + 3, cx + 6, topY + 6, border);
        g.fill(cx - 5, topY + 4, cx + 5, topY + 5, lid);

        // Gift box body
        g.fill(cx - 5, topY + 6, cx + 5, topY + 12, border);
        g.fill(cx - 4, topY + 6, cx + 4, topY + 11, main);
        // Lid overhang shadow line
        g.fill(cx - 4, topY + 6, cx + 4, topY + 7, border);

        // Horizontal gold ribbon across body
        g.fill(cx - 4, topY + 8, cx + 4, topY + 9, ribHi);
        g.fill(cx - 4, topY + 9, cx + 4, topY + 10, ribMid);

        // Vertical gold ribbon over lid + body
        g.fill(cx - 1, topY + 3, cx, topY + 11, ribHi);
        g.fill(cx, topY + 3, cx + 1, topY + 11, ribMid);
        g.fill(cx, topY + 6, cx + 1, topY + 7, ribSh);
    }

    /** Crisp 11x11 crystalline winter snowflake for December 26. */
    static void drawCrystalSnowflake(GuiGraphics g, int cx, int cy, boolean darkBg) {
        int outer = darkBg ? 0xFF7FD0FF : 0xFF2B6F9E;
        int inner = darkBg ? 0xFFE6F7FF : 0xFF5FA6D6;
        int core  = 0xFFFFFFFF;

        // Cardinal spines
        g.fill(cx, cy - 5, cx + 1, cy + 6, outer);
        g.fill(cx - 5, cy, cx + 6, cy + 1, outer);
        g.fill(cx, cy - 3, cx + 1, cy + 4, inner);
        g.fill(cx - 3, cy, cx + 4, cy + 1, inner);

        // Diagonal branches
        for (int d = 1; d <= 3; d++) {
            int c = (d <= 2) ? inner : outer;
            g.fill(cx - d, cy - d, cx - d + 1, cy - d + 1, c);
            g.fill(cx + d, cy - d, cx + d + 1, cy - d + 1, c);
            g.fill(cx - d, cy + d, cx - d + 1, cy + d + 1, c);
            g.fill(cx + d, cy + d, cx + d + 1, cy + d + 1, c);
        }

        // Cardinal crystal chevrons
        g.fill(cx - 1, cy - 4, cx, cy - 3, outer);
        g.fill(cx + 1, cy - 4, cx + 2, cy - 3, outer);
        g.fill(cx - 1, cy + 4, cx, cy + 5, outer);
        g.fill(cx + 1, cy + 4, cx + 2, cy + 5, outer);
        g.fill(cx - 4, cy - 1, cx - 3, cy, outer);
        g.fill(cx - 4, cy + 1, cx - 3, cy + 2, outer);
        g.fill(cx + 4, cy - 1, cx + 5, cy, outer);
        g.fill(cx + 4, cy + 1, cx + 5, cy + 2, outer);

        // Bright crystal center
        g.fill(cx, cy, cx + 1, cy + 1, core);
    }

    /**
     * Bold festive snow cap, pine garland with glowing lights, and centered crimson-gold bow
     * draped directly onto the top wooden calendar frame.
     */
    static void drawFestiveFrameOverlay(GuiGraphics g, int frameX, int frameY, int frameW) {
        // 1. Fluffy snow cap resting along the top rim of the wooden frame
        int snowHi = 0xF5F8FCFF;
        int snowSh = 0xD8D4E6F5;
        g.fill(frameX + 2, frameY - 1, frameX + frameW - 2, frameY + 2, snowHi);
        g.fill(frameX + 1, frameY, frameX + frameW - 1, frameY + 2, snowHi);
        for (int sx = frameX + 6; sx < frameX + frameW - 10; sx += 18) {
            g.fill(sx, frameY + 2, sx + 9, frameY + 3, snowSh);
            g.fill(sx + 2, frameY + 3, sx + 7, frameY + 4, 0x99CFE2F4);
        }

        // 2. Pine garland band + brighter glowing fairy lights along the lower lip of the top frame
        int left = frameX + 10;
        int right = frameX + frameW - 10;
        int garlandY = frameY + WOOD_FRAME - 2;
        g.fill(left, garlandY, right, garlandY + 2, 0xEE184F28);
        for (int gx = left + 2; gx < right - 2; gx += 4) {
            g.fill(gx, garlandY - 1, gx + 2, garlandY + 1, 0xDD2C7A40);
        }

        int[] bulbs = {0xFFFF4242, 0xFFFFDC4A, 0xFF56D8FF, 0xFF52E670};
        int phase = AboutTimeConfig.isReduceMotion() ? 0 : (int) ((Util.getMillis() / 700L) % 2L);
        int cx = frameX + frameW / 2;
        int idx = 0;
        for (int bx = left + 6; bx < right - 6; bx += 18) {
            if (Math.abs(bx - cx) < 12) { idx++; continue; }
            int color = bulbs[idx % bulbs.length];
            boolean lit = ((idx + phase) % 2) == 0;
            int halo = (color & 0x00FFFFFF) | (lit ? 0x66000000 : 0x24000000);
            int by = garlandY + 1;
            g.fill(bx - 1, by - 1, bx + 3, by + 3, halo);
            g.fill(bx, by, bx + 2, by + 2, lit ? color : ((color & 0x00FEFEFE) >>> 1) | 0xFF000000);
            if (lit) g.fill(bx, by, bx + 1, by + 1, 0xEEFFFFFF);
            idx++;
        }

        // 3. Centered crimson & gold ribbon bow perched right on the top wooden frame
        int bowDark = 0xFF8C141A;
        int bowMid  = 0xFFD4262C;
        int bowHi   = 0xFFFF6868;
        int knot    = 0xFFFFD54A;
        int knotHi  = 0xFFFFF4B2;
        int by = frameY + 1;
        // Ribbon tails draping down slightly onto the inner bezel
        g.fill(cx - 4, by + 5, cx - 1, by + 9, bowDark);
        g.fill(cx - 3, by + 5, cx - 2, by + 8, bowMid);
        g.fill(cx + 1, by + 5, cx + 4, by + 9, bowDark);
        g.fill(cx + 2, by + 5, cx + 3, by + 8, bowMid);
        // Left & right crimson bow loops
        g.fill(cx - 9, by, cx - 1, by + 6, bowDark);
        g.fill(cx - 8, by + 1, cx - 2, by + 5, bowMid);
        g.fill(cx - 7, by + 1, cx - 4, by + 2, bowHi);
        g.fill(cx + 1, by, cx + 9, by + 6, bowDark);
        g.fill(cx + 2, by + 1, cx + 8, by + 5, bowMid);
        g.fill(cx + 4, by + 1, cx + 7, by + 2, bowHi);
        // Gold center knot
        g.fill(cx - 2, by + 1, cx + 2, by + 5, 0xFFB88016);
        g.fill(cx - 1, by + 1, cx + 1, by + 5, knot);
        g.fill(cx - 1, by + 1, cx, by + 3, knotHi);
    }

    /** Gentle falling snowflakes drifting softly behind the calendar frame during Dec 24-26. */
    static void drawFestiveSnowfall(GuiGraphics g, int screenW, int screenH) {
        if (screenW <= 0 || screenH <= 0) return;
        float t = AboutTimeConfig.isReduceMotion() ? 12.0f : (Util.getMillis() % 120000L) / 1000.0f;
        int count = 26;
        for (int i = 0; i < count; i++) {
            int hash = i * 73856093 ^ 0x5A3C91;
            float baseX = ((hash & 0x3FF) / 1024.0f) * screenW;
            float baseY = (((hash >>> 10) & 0x3FF) / 1024.0f) * screenH;
            float speed = 10.0f + (i % 5) * 3.5f;
            float sway = (float) Math.sin(t * (0.7f + (i % 3) * 0.25f) + i * 1.3f) * (6.0f + (i % 4) * 2.0f);
            int x = Math.floorMod(Math.round(baseX + sway), screenW);
            int y = Math.floorMod(Math.round(baseY + t * speed), screenH);
            int size = (i % 4 == 0) ? 2 : 1;
            int alpha = (i % 3 == 0) ? 0x99 : 0x66;
            int col = (alpha << 24) | 0xE8F6FF;
            g.fill(x, y, x + size, y + size, col);
            if (size == 2) {
                g.fill(x - 1, y, x + 3, y + 1, 0x38E8F6FF);
                g.fill(x, y - 1, x + 1, y + 3, 0x38E8F6FF);
            }
        }
    }

    private static void drawCornerFlourish(GuiGraphics g, int x, int y, int w, int h, int color) {
        // Subtle 4px L-brackets + tiny corner pip in all 4 corners
        int r = x + w - 1;
        int b = y + h - 1;
        g.fill(x, y, x + 4, y + 1, color); g.fill(x, y, x + 1, y + 4, color); g.fill(x + 2, y + 2, x + 3, y + 3, color);
        g.fill(r - 3, y, r + 1, y + 1, color); g.fill(r, y, r + 1, y + 4, color); g.fill(r - 2, y + 2, r - 1, y + 3, color);
        g.fill(x, b, x + 4, b + 1, color); g.fill(x, b - 3, x + 1, b + 1, color); g.fill(x + 2, b - 2, x + 3, b - 1, color);
        g.fill(r - 3, b, r + 1, b + 1, color); g.fill(r, b - 3, r + 1, b + 1, color); g.fill(r - 2, b - 2, r - 1, b - 1, color);
    }

    private static void drawBotanicalCorner(GuiGraphics g, int cx, int cy, int dx, int dy) {
        int petal = 0xCCE398AE;
        int center = 0xDDF4D688;
        int leaf = 0xBB7FA270;
        // 3x3 tiny cross blossom + two delicate leaf pixels
        g.fill(cx + dx, cy, cx + dx + 1, cy + 1, petal);
        g.fill(cx, cy + dy, cx + 1, cy + dy + 1, petal);
        g.fill(cx + dx * 2, cy + dy, cx + dx * 2 + 1, cy + dy + 1, petal);
        g.fill(cx + dx, cy + dy * 2, cx + dx + 1, cy + dy * 2 + 1, petal);
        g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, center);
        g.fill(cx + dx * 3, cy, cx + dx * 3 + 1, cy + 1, leaf);
        g.fill(cx, cy + dy * 3, cx + 1, cy + dy * 3 + 1, leaf);
    }

    static void drawNavPair(GuiGraphics g, int x, int y, int btnW, int btnH,
                            boolean leftGroup, int mouseX, int mouseY) {
        CalendarPaper p = activePaper;
        int totalW = btnW * 2;
        boolean hoverFirst = mouseX >= x && mouseX < x + btnW && mouseY >= y && mouseY < y + btnH;
        boolean hoverSecond = mouseX >= x + btnW && mouseX < x + totalW && mouseY >= y && mouseY < y + btnH;

        g.fill(x, y, x + btnW, y + btnH, hoverFirst ? p.guiNavHover : p.guiNavBg);
        drawBevel(g, x, y, btnW, btnH, false);
        g.fill(x + btnW, y, x + totalW, y + btnH, hoverSecond ? p.guiNavHover : p.guiNavBg);
        drawBevel(g, x + btnW, y, btnW, btnH, false);

        drawRectBorder(g, x, y, totalW, btnH, p.guiNavBorder);
        g.fill(x + btnW, y + 1, x + btnW + 1, y + btnH - 1, p.guiNavBorder);

        int cy = y + btnH / 2;
        int c1 = x + btnW / 2;
        int c2 = x + btnW + btnW / 2;
        if (leftGroup) {
            drawDoubleChevron(g, c1, cy, true, p.guiTextNav);
            drawChevron(g, c2, cy, true, p.guiTextNav);
        } else {
            drawChevron(g, c1, cy, false, p.guiTextNav);
            drawDoubleChevron(g, c2, cy, false, p.guiTextNav);
        }
    }

    private static void drawChevron(GuiGraphics g, int cx, int cy, boolean left, int color) {
        int dir = left ? 1 : -1;
        // Crisp 5px-tall symmetrical pixel chevron (3px wide)
        int tipX = cx - dir;
        g.fill(tipX, cy, tipX + 1, cy + 1, color);
        g.fill(tipX + dir, cy - 1, tipX + dir + 1, cy + 2, color);
        g.fill(tipX + dir * 2, cy - 2, tipX + dir * 2 + 1, cy, color);
        g.fill(tipX + dir * 2, cy + 1, tipX + dir * 2 + 1, cy + 3, color);
    }

    private static void drawDoubleChevron(GuiGraphics g, int cx, int cy, boolean left, int color) {
        drawChevron(g, cx - 2, cy, left, color);
        drawChevron(g, cx + 2, cy, left, color);
    }

    static void drawMoonIcon(GuiGraphics g, MoonPhase phase, int x, int y) {
        if (phase == null) return;
        g.blit(MOON_PHASES, x, y, 8, 8, phase.ordinal() * 8f, 0f, 8, 8, 64, 8);
    }

    public static void drawRectBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Optically centers Minecraft's 7px-tall bitmap glyphs inside a box of height {@code h}. */
    static int centerTextY(int y, int h) {
        return y + (h - 7) / 2;
    }

    public static void drawParchmentButton(GuiGraphics g, Font font, int x, int y, int w, int h,
                                    String label, int mouseX, int mouseY, boolean active) {
        CalendarPaper p = activePaper;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int bg = active ? p.guiTodayFill : (hover ? p.guiNavHover : p.guiNavBg);
        int border = active ? p.guiTodayBorder : p.guiNavBorder;
        int fg = active ? p.guiTextToday : p.guiTextNav;
        g.fill(x, y, x + w, y + h, bg);
        drawBevel(g, x, y, w, h, active);
        drawRectBorder(g, x, y, w, h, border);
        g.drawString(font, label, x + (w - font.width(label)) / 2, centerTextY(y, h), fg, false);
    }

    static void drawPackChip(GuiGraphics g, Font font, int x, int y, int w, int h,
                             String label, int mouseX, int mouseY, boolean enabled) {
        CalendarPaper p = activePaper;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int bg = enabled ? p.guiTodayFill : (hover ? p.guiNavHover : p.guiNavBg);
        int border = enabled ? p.guiTodayBorder : p.guiNavBorder;
        int fg = enabled ? p.guiTextToday : p.guiTextDayDim;
        g.fill(x, y, x + w, y + h, bg);
        drawBevel(g, x, y, w, h, enabled);
        drawRectBorder(g, x, y, w, h, border);

        int pipSize = 5;
        int gap = 3;
        int totalW = pipSize + gap + font.width(label);
        int sx = x + Math.max(3, (w - totalW) / 2);
        int textY = centerTextY(y, h);
        int py = textY + 1;
        if (enabled) {
            g.fill(sx, py, sx + pipSize, py + pipSize, fg);
        } else {
            drawRectBorder(g, sx, py, pipSize, pipSize, fg);
        }
        g.drawString(font, label, sx + pipSize + gap, textY, fg, false);
    }

    static void drawVisibilitySegmented(GuiGraphics g, Font font, int x, int y, int w, int h,
                                        String privateLabel, String publicLabel,
                                        int mouseX, int mouseY, boolean isPublic) {
        CalendarPaper p = activePaper;
        int half = w / 2;
        boolean hoverLeft = mouseX >= x && mouseX < x + half && mouseY >= y && mouseY < y + h;
        boolean hoverRight = mouseX >= x + half && mouseX < x + w && mouseY >= y && mouseY < y + h;

        int leftBg = !isPublic ? p.guiTodayFill : (hoverLeft ? p.guiNavHover : p.guiNavBg);
        int rightBg = isPublic ? p.guiTodayFill : (hoverRight ? p.guiNavHover : p.guiNavBg);
        int leftFg = !isPublic ? p.guiTextToday : p.guiTextDayDim;
        int rightFg = isPublic ? p.guiTextToday : p.guiTextDayDim;

        // Left half (Private)
        g.fill(x, y, x + half, y + h, leftBg);
        drawBevel(g, x, y, half, h, !isPublic);
        // Right half (Public)
        g.fill(x + half, y, x + w, y + h, rightBg);
        drawBevel(g, x + half, y, w - half, h, isPublic);

        // Unified outer border + single clean center divider
        drawRectBorder(g, x, y, w, h, p.guiNavBorder);
        g.fill(x + half, y + 1, x + half + 1, y + h - 1, p.guiNavBorder);

        int textY = centerTextY(y, h);

        // Subtle padlock glyph + Private label
        int lw = 5 + 3 + font.width(privateLabel);
        int lx = x + Math.max(3, (half - lw) / 2);
        int ly = textY + 1;
        // Shackle
        g.fill(lx + 1, ly, lx + 4, ly + 1, leftFg);
        g.fill(lx + 1, ly + 1, lx + 2, ly + 3, leftFg);
        g.fill(lx + 3, ly + 1, lx + 4, ly + 3, leftFg);
        // Lock body
        g.fill(lx, ly + 3, lx + 5, ly + 6, leftFg);
        g.drawString(font, privateLabel, lx + 8, textY, leftFg, false);

        // Cyan share pip (matching the grid badge!) + Public label
        int rw = 5 + 3 + font.width(publicLabel);
        int rx = x + half + Math.max(3, ((w - half) - rw) / 2);
        int ry = textY + 1;
        g.fill(rx, ry, rx + 5, ry + 5, isPublic ? 0xCC1E2B3A : p.guiNavBorder);
        g.fill(rx + 1, ry + 1, rx + 4, ry + 4, isPublic ? 0xFF56C2E8 : rightFg);
        g.drawString(font, publicLabel, rx + 8, textY, rightFg, false);
    }

    static void drawDangerButton(GuiGraphics g, Font font, int x, int y, int w, int h,
                                 String label, int mouseX, int mouseY) {
        CalendarPaper p = activePaper;
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        boolean darkTheme = p.isDarkSurface();
        int bg = hover ? (darkTheme ? 0xFF6B2828 : 0xFFE8B4A8) : (darkTheme ? 0xFF442428 : 0xFFDFC7AF);
        int border = hover ? (darkTheme ? 0xFFE06A6A : 0xFF9E2B25) : (darkTheme ? 0xFF8C4848 : 0xFFA45A4A);
        int fg = darkTheme ? 0xFFFFC8C0 : 0xFF7A1E1A;
        g.fill(x, y, x + w, y + h, bg);
        drawBevel(g, x, y, w, h, false);
        drawRectBorder(g, x, y, w, h, border);

        String text = "\u00D7 " + label;
        g.drawString(font, text, x + (w - font.width(text)) / 2, centerTextY(y, h), fg, false);
    }

    private static void drawBevel(GuiGraphics g, int x, int y, int w, int h, boolean pressed) {
        if (w < 4 || h < 4) return;
        int top = pressed ? 0x26000000 : 0x38FFFFFF;
        int bot = pressed ? 0x24FFFFFF : 0x24000000;
        g.fill(x + 1, y + 1, x + w - 1, y + 2, top);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, top);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, bot);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, bot);
    }

    public static void drawCentered(GuiGraphics g, Font font, String text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, false);
    }

    public static void drawCentered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        drawCentered(g, font, text.getString(), cx, y, color);
    }
}
