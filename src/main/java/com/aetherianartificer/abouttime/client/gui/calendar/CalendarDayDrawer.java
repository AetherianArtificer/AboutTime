package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.time.MoonPhase;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scrollable "Day Agenda" side drawer that slides out from the right edge of the calendar
 * when a player clicks any day cell. Handles 0 to 100+ events cleanly via category filter chips,
 * viewport-culled event cards, custom pixel-art badges, and a draggable scrollbar.
 */
final class CalendarDayDrawer {
    interface Callbacks {
        void stepDay(int delta);
        void openStickers();
        void onStateChanged();
    }

    static final int DRAWER_W = 166;
    private static final int OPEN_OVERLAP = 4;
    private static final int DRAWER_PAD = 7;
    private static final int CONTENT_PAD = 6;
    private static final int DRAWER_ANIM_MS = 190;
    private static final int SCROLLBAR_W = 4;
    private static final int CARD_GAP = 4;
    private static final int FOOTER_H = 22;
    private static final String CAT_STICKERS = "__stickers__";

    private record FilterChip(int x, int y, int w, int h, @Nullable String category, String label) {}

    private final List<CalendarLayout.HitRect> hits = new ArrayList<>();
    private boolean open = false;
    private int selYear = 1;
    private int selMonth = 1;
    private int selDay = 1;
    @Nullable private String activeCategory = null;

    private int drawerX, drawerY, drawerH, drawerXOpen, drawerXClosed;
    private float anim = 0f, ease = 0f;
    private long animLastMs = 0L;
    private boolean interactive = false;

    private int listTop, listBottom, listLeft, listWidth;
    private double scrollY = 0;
    private double maxScrollY = 0;
    private boolean draggingScrollbar = false;
    private double dragStartMouseY = 0;
    private double dragStartScrollY = 0;

    boolean isOpen() { return open; }
    boolean isVisible() { return anim > 0.0015f; }

    boolean isSelected(int year, int month, int day) {
        return open && selYear == year && selMonth == month && selDay == day;
    }

    int selectedYear() { return selYear; }
    int selectedMonth() { return selMonth; }
    int selectedDay() { return selDay; }

    int reserveWidth() {
        return DRAWER_W - OPEN_OVERLAP + 19;
    }

    /** Current animated right edge of this drawer in virtual pixels, for positioning the Stickers tab cleanly. */
    int animatedRightEdge(CalendarLayout layout) {
        if (anim <= 0.0015f) return layout.calRight();
        return Math.max(layout.calRight(), drawerX + DRAWER_W);
    }

    void openDay(int year, int month, int day, CalendarLayout layout) {
        boolean sameDay = open && selYear == year && selMonth == month && selDay == day;
        selYear = year;
        selMonth = month;
        selDay = day;
        open = true;
        if (!sameDay) {
            activeCategory = null;
            scrollY = 0;
        }
        relayout(layout);
    }

    void toggleDay(int year, int month, int day, CalendarLayout layout) {
        if (open && selYear == year && selMonth == month && selDay == day) {
            close(layout);
        } else {
            openDay(year, month, day, layout);
        }
    }

    void setDay(int year, int month, int day, CalendarLayout layout) {
        selYear = year;
        selMonth = month;
        selDay = day;
        activeCategory = null;
        scrollY = 0;
        relayout(layout);
    }

    void close(CalendarLayout layout) {
        if (!open) return;
        open = false;
        draggingScrollbar = false;
        relayout(layout);
    }

    void relayout(CalendarLayout layout) {
        drawerXOpen = layout.calRight() - OPEN_OVERLAP;
        drawerXClosed = layout.calRight() - DRAWER_W - 2;
        drawerX = open ? drawerXOpen : drawerXClosed;
        drawerY = layout.calTop();
        drawerH = Math.max(160, layout.calBottom() - layout.calTop());
    }

    void beginFrame() {
        hits.clear();
        updateAnim();
        ease = anim * anim * (3f - 2f * anim);
        drawerX = Math.round(drawerXClosed + (drawerXOpen - drawerXClosed) * ease);
        interactive = open && anim > 0.999f;
    }

    void render(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                int vmx, int vmy, Callbacks cb) {
        if (anim <= 0.0015f) return;

        var paper = CalendarTheme.paper();
        CalendarTheme.drawPlankBox(g, layout.uiScale, drawerX, drawerY, DRAWER_W, drawerH);
        CalendarTheme.drawPaperSurface(g, layout.uiScale, drawerX + DRAWER_PAD, drawerY + DRAWER_PAD,
                DRAWER_W - 2 * DRAWER_PAD, drawerH - 2 * DRAWER_PAD);

        int cl = innerLeft();
        int iw = innerWidth();
        int y = drawerY + DRAWER_PAD + CONTENT_PAD;

        // 1. Top navigation bar: [<] [Day Agenda] [>] [x]
        int btnS = 14;
        int closeX = cl + iw - btnS;
        int nextX = closeX - btnS - 2;
        int prevX = cl;

        drawMiniBtn(g, font, prevX, y, btnS, btnS, "<", vmx, vmy);
        drawMiniBtn(g, font, nextX, y, btnS, btnS, ">", vmx, vmy);
        drawMiniBtn(g, font, closeX, y, btnS, btnS, "\u00D7", vmx, vmy);

        hits.add(new CalendarLayout.HitRect(prevX, y, btnS, btnS, () -> cb.stepDay(-1)));
        hits.add(new CalendarLayout.HitRect(nextX, y, btnS, btnS, () -> cb.stepDay(1)));
        hits.add(new CalendarLayout.HitRect(closeX, y, btnS, btnS, () -> {
            close(layout);
            cb.onStateChanged();
        }));

        String titleText = Component.translatableWithFallback("gui.abouttime.day_agenda.title", "Day Agenda").getString();
        int titleAreaW = Math.max(20, nextX - (prevX + btnS + 4));
        String trimmedTitle = trimToWidth(font, titleText, titleAreaW);
        CalendarTheme.drawCentered(g, font, trimmedTitle, prevX + btnS + 2 + titleAreaW / 2,
                CalendarTheme.centerTextY(y, btnS), paper.guiTextHeader);
        y += btnS + 4;

        // 2. Full date header + sub-season/solar-term + relative countdown + moon phase
        String dateHeader = formatDateHeader(snap, selYear, selMonth, selDay);
        List<FormattedCharSequence> dateLines = font.split(Component.literal(dateHeader), iw);
        for (FormattedCharSequence line : dateLines) {
            g.drawString(font, line, cl, y, paper.guiTextHeader, false);
            y += font.lineHeight + 1;
        }

        long selWorldDay = snap.worldDayAtYearStart(selYear) + snap.daysBeforeMonth(selYear, selMonth) + (selDay - 1);
        long dayDelta = selWorldDay - snap.worldDay();
        Component phaseComp = CalendarDayRegistry.phaseForDay(snap, selYear, selMonth, selDay);
        Component relComp = CalendarDayRegistry.relativeDayLabel(dayDelta);

        if (phaseComp != null) {
            Season season = CalendarDayRegistry.seasonForViewedMonth(snap, selYear, selMonth);
            int accent = CalendarGridRenderer.readableAccentColor(
                    CalendarDayRegistry.seasonAccentColor(season), paper.isDarkSurface());
            String phaseStr = trimToWidth(font, phaseComp.getString(), iw);
            g.drawString(font, phaseStr, cl, y, accent, false);
            y += font.lineHeight + 1;
        }

        // Gather all sorted events + stickers for this day (including active tonight lunar events)
        List<CalendarMarker> allMarkers = CalendarDayRegistry.resolvedMarkersForDay(snap, selYear, selMonth, selDay);

        // Relative countdown (+ moon phase only when no special lunar event replaces it in the agenda below)
        CalendarMarker lunar = CalendarDayRegistry.findLunarMarker(allMarkers);
        int metaX = cl;
        if (AboutTimeSettings.showMoonPhases() && lunar == null) {
            MoonPhase moon = MoonPhase.forDay(selWorldDay + moonAnchorShift(snap));
            CalendarTheme.drawMoonIcon(g, moon, metaX, y);
            metaX += 11;
            String meta = relComp.getString() + " \u2022 " + moon.displayName().getString();
            g.drawString(font, trimToWidth(font, meta, cl + iw - metaX), metaX, y, paper.guiTextDayDim, false);
        } else {
            g.drawString(font, trimToWidth(font, relComp.getString(), iw), metaX, y, paper.guiTextDayDim, false);
        }
        y += font.lineHeight + 4;

        // Rule beneath date block
        g.fill(cl, y, cl + iw, y + 1, paper.guiCellBorder);
        y += 4;

        List<CalendarSticker> dayStickers = stickersForDay(selYear, selMonth, selDay);

        // Count categories to decide whether to render filter chips
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        for (CalendarMarker m : allMarkers) {
            String cat = CalendarDayRegistry.normalizeCategory(m.category());
            categoryCounts.merge(cat, 1, Integer::sum);
        }
        if (!dayStickers.isEmpty()) {
            categoryCounts.put(CAT_STICKERS, dayStickers.size());
        }

        if (activeCategory != null && !categoryCounts.containsKey(activeCategory)) {
            activeCategory = null;
            scrollY = 0;
        }

        // 3. Category filter chips (only when 2+ distinct categories exist on this day)
        if (categoryCounts.size() >= 2) {
            List<FilterChip> chips = layoutFilterChips(font, cl, iw, y, allMarkers.size() + dayStickers.size(), categoryCounts);
            int maxChipBottom = y;
            for (FilterChip chip : chips) {
                boolean active = (chip.category() == null && activeCategory == null)
                        || (chip.category() != null && chip.category().equals(activeCategory));
                boolean hover = interactive && vmx >= chip.x() && vmx < chip.x() + chip.w()
                        && vmy >= chip.y() && vmy < chip.y() + chip.h();
                int bg = active ? paper.guiTodayFill : (hover ? paper.guiNavHover : paper.guiNavBg);
                int border = active ? paper.guiTodayBorder : paper.guiNavBorder;
                int fg = active ? paper.guiTextToday : paper.guiTextDay;
                g.fill(chip.x(), chip.y(), chip.x() + chip.w(), chip.y() + chip.h(), bg);
                CalendarTheme.drawRectBorder(g, chip.x(), chip.y(), chip.w(), chip.h(), border);
                CalendarTheme.drawCentered(g, font, chip.label(), chip.x() + chip.w() / 2,
                        CalendarTheme.centerTextY(chip.y(), chip.h()), fg);
                hits.add(new CalendarLayout.HitRect(chip.x(), chip.y(), chip.w(), chip.h(), () -> {
                    activeCategory = chip.category();
                    scrollY = 0;
                }));
                maxChipBottom = Math.max(maxChipBottom, chip.y() + chip.h());
            }
            y = maxChipBottom + 4;
            g.fill(cl, y, cl + iw, y + 1, (paper.guiCellBorder & 0x00FFFFFF) | 0x88000000);
            y += 4;
        }

        // 4. Compute scrollable list bounds (reserving footer at bottom)
        int footerTop = drawerY + drawerH - DRAWER_PAD - FOOTER_H;
        listLeft = cl;
        listTop = y;
        listBottom = Math.max(listTop + 24, footerTop - 3);
        int viewportH = listBottom - listTop;

        // Filter items according to activeCategory
        List<CalendarMarker> shownMarkers = new ArrayList<>();
        if (!CAT_STICKERS.equals(activeCategory)) {
            for (CalendarMarker m : allMarkers) {
                if (activeCategory == null || activeCategory.equals(CalendarDayRegistry.normalizeCategory(m.category()))) {
                    shownMarkers.add(m);
                }
            }
        }
        List<CalendarSticker> shownStickers = (activeCategory == null || CAT_STICKERS.equals(activeCategory))
                ? dayStickers : List.of();

        // First measure total content height to know whether scrollbar is needed
        int contentWNoBar = iw;
        int contentWWithBar = iw - SCROLLBAR_W - 3;
        int totalH = measureAgendaHeight(font, shownMarkers, shownStickers, contentWNoBar);
        boolean needsScroll = totalH > viewportH;
        listWidth = needsScroll ? contentWWithBar : contentWNoBar;
        if (needsScroll) {
            totalH = measureAgendaHeight(font, shownMarkers, shownStickers, listWidth);
        }
        maxScrollY = Math.max(0, totalH - viewportH);
        scrollY = Math.max(0, Math.min(scrollY, maxScrollY));

        // 5. Render scissored scrollable agenda list (viewport-culled for 100+ events!)
        CalendarTheme.enableVirtualScissor(g, layout.uiScale, listLeft, listTop, listLeft + listWidth, listBottom);
        if (shownMarkers.isEmpty() && shownStickers.isEmpty()) {
            Component emptyText = Component.translatableWithFallback(
                    "gui.abouttime.day_agenda.empty", "No events on this day.");
            drawWrapped(g, font, emptyText, listLeft + 4, listTop + 10, listWidth - 8, paper.guiTextDayDim, true);
        } else {
            int curY = listTop - (int) Math.round(scrollY);
            for (CalendarMarker m : shownMarkers) {
                int cardH = measureMarkerCardHeight(font, m, listWidth);
                if (curY + cardH >= listTop - 4 && curY <= listBottom + 4) {
                    renderMarkerCard(g, font, m, listLeft, curY, listWidth, cardH);
                }
                curY += cardH + CARD_GAP;
            }
            for (CalendarSticker s : shownStickers) {
                int cardH = measureStickerCardHeight(font, s, listWidth);
                if (curY + cardH >= listTop - 4 && curY <= listBottom + 4) {
                    renderStickerCard(g, font, s, listLeft, curY, listWidth, cardH);
                }
                curY += cardH + CARD_GAP;
            }
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();

        // Slim parchment scrollbar when needed
        if (maxScrollY > 0) {
            int trackX = cl + iw - SCROLLBAR_W;
            int trackH = viewportH;
            g.fill(trackX, listTop, trackX + SCROLLBAR_W, listBottom,
                    paper.isDarkSurface() ? 0x33FFFFFF : 0x26000000);
            int thumbH = Math.max(14, Math.round(trackH * (trackH / (float) (trackH + maxScrollY))));
            int thumbY = listTop + Math.round((trackH - thumbH) * (float) (scrollY / maxScrollY));
            int thumbColor = draggingScrollbar ? paper.guiTodayBorder : paper.guiNavBorder;
            g.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbH, thumbColor);
            g.fill(trackX, thumbY, trackX + 1, thumbY + thumbH, 0x44FFFFFF);
        }

        // 6. Footer: event count + quick "Add Sticker" button
        g.fill(cl, footerTop, cl + iw, footerTop + 1, paper.guiCellBorder);
        int totalItems = allMarkers.size() + dayStickers.size();
        String countStr = totalItems == 1
                ? Component.translatableWithFallback("gui.abouttime.day_agenda.count_one", "1 item").getString()
                : Component.translatableWithFallback("gui.abouttime.day_agenda.count_many", "%s items", totalItems).getString();
        int btnH = 15;
        int btnY = footerTop + (FOOTER_H - btnH) / 2 + 1;

        if (StickerCatalog.hasAnyPack()) {
            String addLabel = Component.translatableWithFallback("gui.abouttime.day_agenda.add_sticker", "+ Sticker").getString();
            int btnW = Math.min(iw - 40, font.width(addLabel) + 10);
            int btnX = cl + iw - btnW;
            CalendarTheme.drawParchmentButton(g, font, btnX, btnY, btnW, btnH, addLabel, vmx, vmy, false);
            hits.add(new CalendarLayout.HitRect(btnX, btnY, btnW, btnH, () -> {
                close(layout);
                cb.openStickers();
            }));
            g.drawString(font, trimToWidth(font, countStr, btnX - cl - 4),
                    cl, CalendarTheme.centerTextY(btnY, btnH), paper.guiTextDayDim, false);
        } else {
            g.drawString(font, trimToWidth(font, countStr, iw),
                    cl, CalendarTheme.centerTextY(btnY, btnH), paper.guiTextDayDim, false);
        }

        if (!interactive) {
            hits.clear();
        }
    }

    private int measureAgendaHeight(Font font, List<CalendarMarker> markers, List<CalendarSticker> stickers, int cardW) {
        int h = 0;
        for (CalendarMarker m : markers) {
            h += measureMarkerCardHeight(font, m, cardW) + CARD_GAP;
        }
        for (CalendarSticker s : stickers) {
            h += measureStickerCardHeight(font, s, cardW) + CARD_GAP;
        }
        return h > 0 ? h - CARD_GAP : 0;
    }

    private int measureMarkerCardHeight(Font font, CalendarMarker m, int cardW) {
        int textW = Math.max(24, cardW - 24);
        List<FormattedCharSequence> titleLines = font.split(m.titleComponent(), textW);
        int h = 4 + Math.max(1, titleLines.size()) * (font.lineHeight + 1);
        if (m.hasDescription()) {
            List<FormattedCharSequence> descLines = font.split(m.descriptionComponent(), Math.max(24, cardW - 10));
            h += 2 + descLines.size() * (font.lineHeight + 1);
        }
        return Math.max(20, h + 3);
    }

    private void renderMarkerCard(GuiGraphics g, Font font, CalendarMarker m, int x, int y, int w, int h) {
        var paper = CalendarTheme.paper();
        String cat = CalendarDayRegistry.normalizeCategory(m.category());
        boolean isLunar = "lunar".equals(cat);
        int accentRgb = m.color() & 0x00FFFFFF;
        if (accentRgb == 0) accentRgb = CalendarDayRegistry.categoryMeta(cat).defaultColor() & 0x00FFFFFF;

        // Card fill & border (lunar events get a soft tinted banner highlight)
        int fill = paper.guiCellFill;
        g.fill(x, y, x + w, y + h, fill);
        if (isLunar) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, (paper.isDarkSurface() ? 0x33000000 : 0x22000000) | accentRgb);
        }
        CalendarTheme.drawRectBorder(g, x, y, w, h,
                isLunar ? (0xAA000000 | accentRgb) : paper.guiCellBorder);
        // 2px colored left accent bar
        g.fill(x + 1, y + 1, x + 3, y + h - 1, 0xFF000000 | accentRgb);

        // 12x12 native pixel-art badge or item sprite
        CalendarDayRegistry.drawBadge(g, m, x + 5, y + 3, 12);

        // Title
        int tx = x + 20;
        int textW = Math.max(24, w - 24);
        int titleColor = isLunar
                ? CalendarGridRenderer.readableAccentColor(accentRgb, paper.isDarkSurface())
                : paper.guiTextHeader;
        List<FormattedCharSequence> titleLines = font.split(m.titleComponent(), textW);
        int cy = y + 4;
        for (FormattedCharSequence line : titleLines) {
            g.drawString(font, line, tx, cy, titleColor, false);
            cy += font.lineHeight + 1;
        }

        // Wrapped description
        if (m.hasDescription()) {
            cy += 1;
            List<FormattedCharSequence> descLines = font.split(m.descriptionComponent(), Math.max(24, w - 10));
            for (FormattedCharSequence line : descLines) {
                g.drawString(font, line, x + 6, cy, paper.guiTextDayDim, false);
                cy += font.lineHeight + 1;
            }
        }
    }

    private int measureStickerCardHeight(Font font, CalendarSticker s, int cardW) {
        int textW = Math.max(24, cardW - 24);
        String cap = (s.caption() != null && !s.caption().isBlank())
                ? s.caption()
                : StickerCatalog.displayNameFor(s.textureId());
        List<FormattedCharSequence> lines = font.split(Component.literal(cap), textW);
        return Math.max(22, 4 + lines.size() * (font.lineHeight + 1) + font.lineHeight + 4);
    }

    private void renderStickerCard(GuiGraphics g, Font font, CalendarSticker s, int x, int y, int w, int h) {
        var paper = CalendarTheme.paper();
        g.fill(x, y, x + w, y + h, paper.guiCellFill);
        CalendarTheme.drawRectBorder(g, x, y, w, h, paper.guiCellBorder);
        g.fill(x + 1, y + 1, x + 3, y + h - 1, s.isPublic() ? 0xFF56C2E8 : paper.guiTodayBorder);

        if (StickerCatalog.hasTexture(s.textureId())) {
            ResourceLocation rl = StickerCatalog.parse(s.textureId());
            if (rl != null) g.blit(rl, x + 5, y + 4, 12, 12, 0f, 0f, 12, 12, 12, 12);
        }
        int tx = x + 20;
        int textW = Math.max(24, w - 24);
        String cap = (s.caption() != null && !s.caption().isBlank())
                ? s.caption()
                : StickerCatalog.displayNameFor(s.textureId());
        int cy = y + 4;
        for (FormattedCharSequence line : font.split(Component.literal(cap), textW)) {
            g.drawString(font, line, tx, cy, paper.guiTextDay, false);
            cy += font.lineHeight + 1;
        }
        Component vis = Component.translatable(s.isPublic()
                ? "gui.abouttime.sticker.public_badge"
                : "gui.abouttime.sticker.private_badge");
        g.drawString(font, trimToWidth(font, vis.getString(), textW), tx, cy, paper.guiTextDayDim, false);
    }

    private List<FilterChip> layoutFilterChips(Font font, int cl, int iw, int startY,
                                               int totalCount, Map<String, Integer> counts) {
        List<FilterChip> out = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        keys.add(null);
        labels.add(Component.translatableWithFallback("gui.abouttime.day_agenda.filter_all", "All").getString()
                + " (" + totalCount + ")");

        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            String key = e.getKey();
            String name = CAT_STICKERS.equals(key)
                    ? Component.translatableWithFallback("gui.abouttime.button.sticker", "Stickers").getString()
                    : CalendarDayRegistry.categoryMeta(key).displayName().getString();
            keys.add(key);
            labels.add(name + " " + e.getValue());
        }

        int chipH = 12;
        int gap = 2;
        int x = cl;
        int y = startY;
        for (int i = 0; i < keys.size(); i++) {
            String lbl = labels.get(i);
            int w = Math.min(iw, font.width(lbl) + 8);
            if (x > cl && x + w > cl + iw) {
                x = cl;
                y += chipH + gap;
            }
            out.add(new FilterChip(x, y, w, chipH, keys.get(i), trimToWidth(font, lbl, w - 4)));
            x += w + gap;
        }
        return out;
    }

    boolean isOverDrawer(double vmx, double vmy) {
        return open && vmx >= drawerX && vmx < drawerX + DRAWER_W && vmy >= drawerY && vmy < drawerY + drawerH;
    }

    boolean handleScroll(double vmx, double vmy, double delta) {
        if (!interactive || !isOverDrawer(vmx, vmy)) return false;
        if (maxScrollY <= 0) return true;
        scrollY = Math.max(0, Math.min(maxScrollY, scrollY - delta * 22.0));
        return true;
    }

    boolean handleClick(double vmx, double vmy, int button) {
        if (!interactive || !isOverDrawer(vmx, vmy)) return false;
        if (button != 0) return true;

        for (CalendarLayout.HitRect h : hits) {
            if (h.contains(vmx, vmy)) {
                h.action().run();
                return true;
            }
        }
        // Check scrollbar click/drag
        if (maxScrollY > 0) {
            int trackX = innerLeft() + innerWidth() - SCROLLBAR_W - 2;
            if (vmx >= trackX && vmx <= innerLeft() + innerWidth() + 2 && vmy >= listTop && vmy < listBottom) {
                draggingScrollbar = true;
                dragStartMouseY = vmy;
                dragStartScrollY = scrollY;
                return true;
            }
        }
        return true;
    }

    boolean handleDrag(CalendarLayout layout, double mx, double my, int button) {
        if (!draggingScrollbar || button != 0 || maxScrollY <= 0) return false;
        double vmy = my / layout.uiScale;
        int trackH = Math.max(1, listBottom - listTop);
        int thumbH = Math.max(14, Math.round(trackH * (trackH / (float) (trackH + maxScrollY))));
        int usable = Math.max(1, trackH - thumbH);
        double delta = (vmy - dragStartMouseY) / usable;
        scrollY = Math.max(0, Math.min(maxScrollY, dragStartScrollY + delta * maxScrollY));
        return true;
    }

    boolean handleRelease(int button) {
        if (button == 0 && draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return false;
    }

    private void drawMiniBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, int vmx, int vmy) {
        var paper = CalendarTheme.paper();
        boolean hover = interactive && vmx >= x && vmx < x + w && vmy >= y && vmy < y + h;
        g.fill(x, y, x + w, y + h, hover ? paper.guiNavHover : paper.guiNavBg);
        CalendarTheme.drawRectBorder(g, x, y, w, h, paper.guiNavBorder);
        CalendarTheme.drawCentered(g, font, label, x + w / 2, CalendarTheme.centerTextY(y, h), paper.guiTextNav);
    }

    private static List<CalendarSticker> stickersForDay(int year, int month, int day) {
        List<CalendarSticker> out = new ArrayList<>();
        for (CalendarSticker s : CalendarStickerClientStore.get()) {
            if (s.year() == year && s.monthIndex() == month && s.dayOfMonth() == day) {
                out.add(s);
            }
        }
        return out;
    }

    private static String formatDateHeader(CalendarClientStore.Snapshot snap, int year, int month, int day) {
        List<MonthDef> yearMonths = snap.monthsForYear(year);
        if (yearMonths.isEmpty()) return day + ", " + year;
        int idx = Math.max(0, Math.min(month - 1, yearMonths.size() - 1));
        String monthName = yearMonths.get(idx).commonName().getString();

        int displayYear = year;
        Component yearLabel = Component.empty();
        CalendarClientStore.EraResolved era = snap.resolveEra(year);
        if (era != null) {
            displayYear = era.displayedYear();
            yearLabel = era.nameComponent();
        } else if (snap.hasYearSuffix()) {
            yearLabel = snap.yearSuffixComponent();
        }
        String suffix = yearLabel.getString();

        int dpw = Math.max(1, snap.daysPerWeek());
        int dow = (CalendarLayout.startDayOfWeek(snap, year, idx) + day - 1) % dpw;
        String weekday = (snap.hasWeekdays() && dow >= 0 && dow < snap.weekdays().size())
                ? snap.weekdays().get(dow).longComponent().getString() : "";

        return (weekday.isEmpty() ? "" : weekday + ", ")
                + monthName + " " + day + ", " + displayYear
                + (suffix.isEmpty() ? "" : " " + suffix);
    }

    private static long moonAnchorShift(CalendarClientStore.Snapshot snap) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) return 0L;
        return Math.floorDiv(mc.level.getDayTime(), 24000L) - snap.worldDay();
    }

    private void updateAnim() {
        long now = Util.getMillis();
        if (animLastMs == 0L) animLastMs = now;
        float dt = Math.min(0.1f, (now - animLastMs) / 1000f);
        animLastMs = now;
        float target = open ? 1f : 0f;
        if (AboutTimeConfig.isReduceMotion()) { anim = target; return; }
        float step = dt * (1000f / DRAWER_ANIM_MS);
        anim = anim < target ? Math.min(target, anim + step) : Math.max(target, anim - step);
    }

    private int innerLeft() { return drawerX + DRAWER_PAD + CONTENT_PAD; }
    private int innerWidth() { return DRAWER_W - 2 * (DRAWER_PAD + CONTENT_PAD); }

    private static void drawWrapped(GuiGraphics g, Font font, Component text, int x, int y, int maxW, int color, boolean centered) {
        List<FormattedCharSequence> lines = font.split(text, Math.max(24, maxW));
        int cy = y;
        for (FormattedCharSequence line : lines) {
            int lx = centered ? x + (maxW - font.width(line)) / 2 : x;
            g.drawString(font, line, lx, cy, color, false);
            cy += font.lineHeight + 1;
        }
    }

    private static String trimToWidth(Font font, String text, int maxW) {
        if (maxW <= 4 || font.width(text) <= maxW) return text;
        String ell = "..";
        int ellW = font.width(ell);
        if (maxW <= ellW) return ell;
        return font.plainSubstrByWidth(text, maxW - ellW) + ell;
    }
}
