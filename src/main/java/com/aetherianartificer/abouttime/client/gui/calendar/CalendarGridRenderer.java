package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.LunarEvents;
import com.aetherianartificer.abouttime.time.MoonPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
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

    private static final int TOOLTIP_MAX_EVENTS = 4;

    int hoverDay = -1;
    int hoverDow = -1;
    @Nullable Component hoverNavTooltip = null;
    @Nullable Component hoverPhaseTooltip = null;

    void resetHover() {
        hoverDay = -1;
        hoverDow = -1;
        hoverNavTooltip = null;
        hoverPhaseTooltip = null;
    }

    void renderFrame(GuiGraphics g, CalendarLayout layout) {
        int fx = layout.panelX - CalendarTheme.WOOD_FRAME;
        int fy = layout.panelY - CalendarTheme.WOOD_FRAME;
        int fw = layout.panelW + 2 * CalendarTheme.WOOD_FRAME;
        int fh = layout.panelH + 2 * CalendarTheme.WOOD_FRAME;
        CalendarTheme.drawPlankBox(g, layout.uiScale, fx, fy, fw, fh);
        CalendarTheme.drawPaperSurface(g, layout.uiScale, layout.panelX, layout.panelY, layout.panelW, layout.panelH);
        if (CalendarClientStore.isFestiveHoliday() || CalendarTheme.paper() == com.aetherianartificer.abouttime.block.CalendarPaper.FESTIVE) {
            CalendarTheme.drawFestiveFrameOverlay(g, fx, fy, fw);
        }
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
        if (viewYear == snap.year() && viewMonth == snap.monthIndex()) {
            Component activePhase = CalendarDayRegistry.phaseForDay(snap, viewYear, viewMonth, snap.dayOfMonth());
            if (activePhase != null) {
                yearStr = yearStr + " \u2022 " + activePhase.getString();
            }
        }
        int yearY = layout.contentY + 2;
        CalendarTheme.drawCentered(g, font, yearStr, layout.contentX + layout.contentW / 2, yearY, CalendarTheme.paper().guiTextHeader);

        String monthStr = monthName.getString();
        int monthScaledW = font.width(monthStr) * CalendarTheme.MONTH_SCALE;
        int monthScaledH = font.lineHeight * CalendarTheme.MONTH_SCALE;
        int monthX = layout.contentX + (layout.contentW - monthScaledW) / 2;
        int monthY = yearY + font.lineHeight + 2;
        g.pose().pushPose();
        g.pose().scale(CalendarTheme.MONTH_SCALE, CalendarTheme.MONTH_SCALE, 1.0f);
        g.drawString(font, monthStr, monthX / CalendarTheme.MONTH_SCALE, monthY / CalendarTheme.MONTH_SCALE,
                CalendarTheme.paper().guiTextHeader, false);
        g.pose().popPose();

        int bw = CalendarTheme.NAV_BTN_W;
        int bh = CalendarTheme.NAV_BTN_H;
        int navY = monthY + monthScaledH - bh;
        int leftX = layout.contentX;
        int rightX = layout.contentX + layout.contentW - 2 * bw;

        // Handcrafted seasonal emblems flanking seasonal month titles whenever there is room
        Season season = CalendarDayRegistry.seasonForViewedMonth(snap, viewYear, viewMonth);
        if (season != null) {
            int availGap = monthX - (leftX + 2 * bw);
            if (availGap >= 18) {
                int embY = monthY + (monthScaledH - 12) / 2 - 1;
                CalendarDayRegistry.drawSeasonEmblem(g, season, monthX - 16, embY, 12);
                CalendarDayRegistry.drawSeasonEmblem(g, season, monthX + monthScaledW + 4, embY, 12);
            }
        }

        CalendarTheme.drawNavPair(g, leftX, navY, bw, bh, true, mouseX, mouseY);
        CalendarTheme.drawNavPair(g, rightX, navY, bw, bh, false, mouseX, mouseY);

        registerNavHit(leftX, navY, bw, bh, mouseX, mouseY, "gui.abouttime.nav.prev_year", hits, () -> nav.shiftYear(-1));
        registerNavHit(leftX + bw, navY, bw, bh, mouseX, mouseY, "gui.abouttime.nav.prev_month", hits, () -> nav.shiftMonth(-1));
        registerNavHit(rightX, navY, bw, bh, mouseX, mouseY, "gui.abouttime.nav.next_month", hits, () -> nav.shiftMonth(1));
        registerNavHit(rightX + bw, navY, bw, bh, mouseX, mouseY, "gui.abouttime.nav.next_year", hits, () -> nav.shiftYear(1));

        // Subtle ruled ink divider beneath header (seasonally tinted when viewing a seasonal calendar)
        int ruleY = layout.contentY + CalendarTheme.HEADER_H - 2;
        int baseRule = season != null ? CalendarDayRegistry.seasonAccentColor(season) : CalendarTheme.paper().guiCellBorder;
        int ruleColor = (baseRule & 0x00FFFFFF) | (season != null ? 0xAA000000 : 0x88000000);
        g.fill(layout.contentX, ruleY, layout.contentX + layout.contentW, ruleY + 1, ruleColor);
    }

    private void registerNavHit(int x, int y, int w, int h, int mx, int my, String tooltipKey,
                                List<CalendarLayout.HitRect> hits, Runnable action) {
        if (mx >= x && mx < x + w && my >= y && my < y + h) {
            hoverNavTooltip = Component.translatable(tooltipKey);
        }
        hits.add(new CalendarLayout.HitRect(x, y, w, h, action));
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

    void renderMoonFooter(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap) {
        if (!AboutTimeSettings.showMoonPhases()) return;
        Minecraft mc = Minecraft.getInstance();
        MoonPhase todayMoon = (mc != null && mc.level != null)
                ? MoonPhase.forLevel(mc.level)
                : MoonPhase.forDay(snap.worldDay());
        Optional<LunarEvent> activeEvent = (mc != null && mc.level != null)
                ? LunarEvents.active(mc.level)
                : Optional.empty();

        int gridBottom = layout.gridBottom();
        int parchmentBottom = layout.contentY + layout.contentH + CalendarTheme.INNER_PADDING;
        int centerY = gridBottom + (parchmentBottom - gridBottom) / 2;
        int x = layout.contentX;

        CalendarMarker footerLunar = activeEvent
                .map(ev -> CalendarMarker.fromComponents(
                        ev.id().toString(), "abouttime:lunar_footer", "lunar",
                        ev.title(), ev.description(), "", ev.color(),
                        snap.year(), snap.monthIndex(), snap.dayOfMonth(), false))
                .orElse(null);
        int textOffset;
        if (footerLunar != null) {
            CalendarDayRegistry.drawBadge(g, footerLunar, x, centerY - 6, 12);
            textOffset = 15;
        } else {
            CalendarTheme.drawMoonIcon(g, todayMoon, x, centerY - 4);
            textOffset = 12;
        }
        Component label = activeEvent.map(LunarEvent::title).orElseGet(todayMoon::displayName);
        int textColor = activeEvent
                .map(ev -> readableAccentColor(ev.color(), CalendarTheme.paper().isDarkSurface()))
                .orElse(CalendarTheme.paper().guiTextDayDim);
        g.drawString(font, label, x + textOffset, centerY - font.lineHeight / 2 + 1, textColor, false);
    }

    static int readableAccentColor(int rgb, boolean darkSurface) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        if (!darkSurface && lum > 0.52) {
            double factor = 0.44 / lum;
            r = Math.max(0, Math.min(255, (int) Math.round(r * factor)));
            g = Math.max(0, Math.min(255, (int) Math.round(g * factor)));
            b = Math.max(0, Math.min(255, (int) Math.round(b * factor)));
        } else if (darkSurface && lum < 0.35) {
            r = Math.min(255, r + 90);
            g = Math.min(255, g + 90);
            b = Math.min(255, b + 90);
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    void renderWeekdays(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap) {
        int dpw = Math.max(1, snap.daysPerWeek());
        int labelY = layout.contentY + CalendarTheme.HEADER_H;
        int step = CalendarTheme.CELL_SIZE + CalendarTheme.CELL_GAP;
        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.gridX(), labelY - 3, layout.gridRight(), labelY + CalendarTheme.WEEKDAY_H + 2);
        boolean named = snap.hasWeekdays() && snap.weekdays().size() == dpw;
        int scrollXInt = (int) Math.round(layout.scrollX);
        for (int col = 0; col < dpw; col++) {
            int cellX = layout.gridX() + col * step - scrollXInt;
            String label = named ? snap.weekdays().get(col).shortComponent().getString() : Integer.toString(col + 1);
            CalendarTheme.drawCentered(g, font, label, cellX + CalendarTheme.CELL_SIZE / 2,
                    labelY + (CalendarTheme.WEEKDAY_H - font.lineHeight) / 2, CalendarTheme.paper().guiTextWeekday);
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();
    }

    void renderCells(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                     int viewYear, int viewMonth, @Nullable CalendarDayDrawer dayDrawer,
                     int mouseX, int mouseY, List<CalendarLayout.HitRect> hits, NavCallbacks nav) {
        int dpw = Math.max(1, snap.daysPerWeek());
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (yearMonths.isEmpty()) return;
        int idx = Math.max(0, Math.min(viewMonth - 1, yearMonths.size() - 1));
        int monthDays = yearMonths.get(idx).days();
        int startDow = CalendarLayout.startDayOfWeek(snap, viewYear, idx);
        int rows = Math.max(1, (startDow + monthDays + dpw - 1) / dpw);
        int totalSlots = rows * dpw;
        int prevMonthDays = prevMonthDayCount(snap, viewYear, viewMonth);

        int gridX = layout.gridX();
        int gridRight = layout.gridRight();
        int gridTop = layout.gridTop();
        int gridBottom = layout.gridBottom();
        int sz = CalendarTheme.CELL_SIZE;
        int step = sz + CalendarTheme.CELL_GAP;
        int scrollXInt = (int) Math.round(layout.scrollX);
        int scrollYInt = (int) Math.round(layout.scrollY);
        var paper = CalendarTheme.paper();

        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.phaseGutterX(), gridTop, gridRight, gridBottom);

        // 0. Left-edge seasonal phase gutter (Early/Mid/Late for Serene Seasons, 6 Solar Terms for Ecliptic Seasons)
        if (layout.phaseGutterW > 0 && !layout.rowPhases.isEmpty()) {
            int gx = layout.phaseGutterX();
            int gw = layout.phaseGutterW - 4;
            for (CalendarDayRegistry.RowPhase rp : layout.rowPhases) {
                int ry1 = gridTop + rp.startRow() * step - scrollYInt;
                int ry2 = gridTop + rp.endRow() * step + sz - scrollYInt;
                if (ry2 < gridTop || ry1 > gridBottom) continue;
                int rgb = rp.accentColor() & 0x00FFFFFF;
                int bg = (paper.isDarkSurface() ? 0x26000000 : 0x1A000000) | rgb;
                g.fill(gx, ry1, gx + gw, ry2, bg);
                g.fill(gx, ry1, gx + 2, ry2, 0xCC000000 | rgb);
                CalendarTheme.drawRectBorder(g, gx, ry1, gw, ry2 - ry1, (paper.guiCellBorder & 0x00FFFFFF) | 0x66000000);

                String lbl = rp.shortLabel();
                if (font.width(lbl) > gw - 6) {
                    lbl = font.plainSubstrByWidth(lbl, Math.max(8, gw - 6));
                }
                int textCol = readableAccentColor(rgb, paper.isDarkSurface());
                int textY = CalendarTheme.centerTextY(ry1, ry2 - ry1);
                g.drawString(font, lbl, gx + 5, textY, textCol, false);

                if (mouseX >= gx && mouseX < gx + gw && mouseY >= Math.max(ry1, gridTop) && mouseY < Math.min(ry2, gridBottom)) {
                    hoverPhaseTooltip = rp.fullName();
                }
            }
        }

        boolean isCurrentMonth = viewYear == snap.year() && viewMonth == snap.monthIndex();
        int todayDom = snap.dayOfMonth();
        long monthStartWorldDay = snap.worldDayAtYearStart(viewYear) + snap.daysBeforeMonth(viewYear, viewMonth);
        long moonAnchor = moonAnchorShift(snap);

        // 1. Soft ghosted leading & trailing adjacent-month cells so the calendar forms a complete rectangle
        int ghostFill = (paper.guiCellOther & 0x00FFFFFF) | (paper.isDarkSurface() ? 0x48000000 : 0x55000000);
        int ghostBorder = (paper.guiCellBorder & 0x00FFFFFF) | 0x48000000;
        int ghostText = (paper.guiTextDayDim & 0x00FFFFFF) | 0x80000000;
        for (int slot = 0; slot < totalSlots; slot++) {
            boolean leading = slot < startDow;
            boolean trailing = slot >= startDow + monthDays;
            if (!leading && !trailing) continue;
            int col = slot % dpw;
            int row = slot / dpw;
            int cellX = gridX + col * step - scrollXInt;
            int cellY = gridTop + row * step - scrollYInt;
            if (cellY + sz < gridTop || cellY > gridBottom) continue;
            int ghostDay = leading ? Math.max(1, prevMonthDays - (startDow - 1 - slot)) : (slot - (startDow + monthDays) + 1);

            boolean inGhost = mouseX >= cellX && mouseX < cellX + sz
                    && mouseY >= cellY && mouseY < cellY + sz
                    && mouseX >= gridX && mouseX < gridRight
                    && mouseY >= gridTop && mouseY < gridBottom;
            g.fill(cellX, cellY, cellX + sz, cellY + sz,
                    inGhost ? ((paper.guiCellHover & 0x00FFFFFF) | 0x70000000) : ghostFill);
            CalendarTheme.drawRectBorder(g, cellX, cellY, sz, sz, ghostBorder);
            g.drawString(font, Integer.toString(ghostDay),
                    cellX + CalendarTheme.DAY_NUM_PAD, cellY + CalendarTheme.DAY_NUM_PAD, ghostText, false);

            int delta = leading ? -1 : 1;
            int hitY1 = Math.max(cellY, gridTop);
            int hitY2 = Math.min(cellY + sz, gridBottom);
            int hitX1 = Math.max(cellX, gridX);
            int hitX2 = Math.min(cellX + sz, gridRight);
            if (hitX2 > hitX1 && hitY2 > hitY1) {
                hits.add(new CalendarLayout.HitRect(hitX1, hitY1, hitX2 - hitX1, hitY2 - hitY1,
                        () -> nav.shiftMonth(delta)));
            }
        }

        // 2. Active day cells with phase row tinting, custom badges, "+N" compression, haloed lunar moons, and Today double-frame
        int sheen = paper.isDarkSurface() ? 0x16FFFFFF : 0x28FFFFFF;
        int shade = 0x14000000;
        boolean festiveEgg = CalendarClientStore.isFestiveHoliday();
        boolean viewingFestiveDecember = festiveEgg && yearMonths.size() == 12 && viewMonth == 12;
        for (int d = 1; d <= monthDays; d++) {
            int cellIndex = startDow + d - 1;
            int col = cellIndex % dpw;
            int row = cellIndex / dpw;
            int cellX = gridX + col * step - scrollXInt;
            int cellY = gridTop + row * step - scrollYInt;
            if (cellY + sz < gridTop || cellY > gridBottom) continue;

            boolean today = isCurrentMonth && d == todayDom;
            boolean selected = dayDrawer != null && dayDrawer.isSelected(viewYear, viewMonth, d);
            boolean inCell = mouseX >= cellX && mouseX < cellX + sz
                    && mouseY >= cellY && mouseY < cellY + sz
                    && mouseX >= gridX && mouseX < gridRight
                    && mouseY >= gridTop && mouseY < gridBottom;
            if (inCell) { hoverDay = d; hoverDow = col; }

            boolean festiveEve   = viewingFestiveDecember && d == 24;
            boolean festiveDay   = viewingFestiveDecember && d == 25;
            boolean festiveAfter = viewingFestiveDecember && d == 26;
            boolean festiveFallbackToday = festiveEgg && !viewingFestiveDecember && today;
            boolean festiveGiftCell = festiveDay || festiveFallbackToday;

            List<CalendarMarker> markers = CalendarDayRegistry.resolvedMarkersForDay(snap, viewYear, viewMonth, d);
            CalendarMarker lunarMarker = CalendarDayRegistry.findLunarMarker(markers);

            int fill = today ? paper.guiTodayFill
                    : (inCell ? paper.guiCellHover
                    : (isCurrentMonth ? paper.guiCellFill : paper.guiCellOther));
            int border = selected ? CalendarTheme.SELECT_BORDER
                    : (today ? paper.guiTodayBorder : paper.guiCellBorder);
            int textColor = today ? paper.guiTextToday
                    : (isCurrentMonth ? paper.guiTextDay : paper.guiTextDayDim);

            boolean crimsonFill = false;
            if (festiveGiftCell) {
                if (today) {
                    fill = inCell ? 0xFFD9363C : 0xFFC4262C;
                    border = selected ? CalendarTheme.SELECT_BORDER : 0xFFF2C85B;
                    textColor = 0xFFFFFAEC;
                    crimsonFill = true;
                } else {
                    fill = inCell
                            ? (paper.isDarkSurface() ? 0xFF6B282E : 0xFFF2CFC6)
                            : (paper.isDarkSurface() ? 0xFF541E23 : 0xFFEBC0B5);
                    border = selected ? CalendarTheme.SELECT_BORDER : 0xFFD49E2A;
                    if (paper.isDarkSurface()) textColor = 0xFFFFF4DC;
                }
            } else if (festiveEve && !today) {
                fill = inCell
                        ? (paper.isDarkSurface() ? 0xFF285C3A : 0xFFDCE8D2)
                        : (paper.isDarkSurface() ? 0xFF1F4C30 : 0xFFD4E2C8);
                border = selected ? CalendarTheme.SELECT_BORDER : 0xFF2D7A42;
            } else if (festiveAfter && !today) {
                fill = inCell
                        ? (paper.isDarkSurface() ? 0xFF244963 : 0xFFDAE9F2)
                        : (paper.isDarkSurface() ? 0xFF1D3D54 : 0xFFD1E2EC);
                border = selected ? CalendarTheme.SELECT_BORDER : 0xFF5A9CC4;
            } else if ((festiveEve || festiveAfter) && today) {
                border = selected ? CalendarTheme.SELECT_BORDER : 0xFFF2C85B;
            }

            g.fill(cellX, cellY, cellX + sz, cellY + sz, fill);

            // Whisper-soft progressive row phase wash for Serene / Ecliptic seasonal calendars
            if (!today && !festiveGiftCell && !festiveEve && !festiveAfter && !layout.rowPhases.isEmpty()) {
                int rowTint = rowTintFor(layout.rowPhases, row);
                if (rowTint != 0) {
                    g.fill(cellX + 1, cellY + 1, cellX + sz - 1, cellY + sz - 1, rowTint);
                }
            }

            // Subtle holiday/lunar tinted top band so special days are scannable across the whole month
            if (!markers.isEmpty() && !today && !festiveGiftCell) {
                int topColor = (lunarMarker != null ? lunarMarker.color() : markers.get(0).color()) & 0x00FFFFFF;
                g.fill(cellX + 1, cellY + 1, cellX + sz - 1, cellY + 3, topColor | 0x33000000);
            } else {
                g.fill(cellX + 1, cellY + 1, cellX + sz - 1, cellY + 2, sheen);
            }
            g.fill(cellX + 1, cellY + sz - 2, cellX + sz - 1, cellY + sz - 1, shade);
            CalendarTheme.drawRectBorder(g, cellX, cellY, sz, sz, border);
            if (selected) {
                CalendarTheme.drawRectBorder(g, cellX + 1, cellY + 1, sz - 2, sz - 2, 0xAA4EA2F5);
            } else if (today) {
                int innerRing = festiveGiftCell ? 0xCCF5D062 : (paper.isDarkSurface() ? 0x66FFFFFF : 0x77FFF4D2);
                CalendarTheme.drawRectBorder(g, cellX + 1, cellY + 1, sz - 2, sz - 2, innerRing);
            } else if (festiveGiftCell) {
                CalendarTheme.drawRectBorder(g, cellX + 1, cellY + 1, sz - 2, sz - 2, 0x88F2C85B);
            }

            // Crisp holiday illustrations directly on Dec 24, 25, 26 (drawn beneath player stickers)
            if (festiveEve || festiveGiftCell || festiveAfter) {
                CalendarTheme.drawCellSnowCap(g, cellX, cellY, sz);
                int iconCx = markers.isEmpty() ? (cellX + sz / 2) : (cellX + sz - 9);
                if (festiveEve) {
                    CalendarTheme.drawMiniChristmasTree(g, iconCx, cellY + 14);
                } else if (festiveGiftCell) {
                    CalendarTheme.drawWrappedGift(g, iconCx, cellY + 15, crimsonFill);
                } else {
                    CalendarTheme.drawCrystalSnowflake(g, iconCx, cellY + 21, paper.isDarkSurface() || today);
                }
            }

            g.drawString(font, Integer.toString(d),
                    cellX + CalendarTheme.DAY_NUM_PAD, cellY + CalendarTheme.DAY_NUM_PAD, textColor, false);

            boolean showMoons = AboutTimeSettings.showMoonPhases();
            if (showMoons) {
                MoonPhase moon = MoonPhase.forDay(monthStartWorldDay + (d - 1) + moonAnchor);
                CalendarDayRegistry.drawMoonCellIcon(g, moon, lunarMarker, cellX, cellY, sz);
            }

            // Stacked 12x12 pixel-art badge strip (1-2 clean, 3-5 fanned back-to-front, 6+ fanned + crisp "...")
            List<CalendarMarker> cellBadges = markers;
            if (showMoons && lunarMarker != null) {
                cellBadges = new ArrayList<>(markers.size());
                for (CalendarMarker m : markers) {
                    if (!"lunar".equals(CalendarDayRegistry.normalizeCategory(m.category()))) {
                        cellBadges.add(m);
                    }
                }
            }
            if (!cellBadges.isEmpty()) {
                int badgeY = cellY + sz - 14;
                int count = cellBadges.size();
                if (count == 1) {
                    CalendarDayRegistry.drawBadge(g, cellBadges.get(0), cellX + 3, badgeY, 12);
                } else if (count == 2) {
                    CalendarDayRegistry.drawBadge(g, cellBadges.get(0), cellX + 3, badgeY, 12);
                    CalendarDayRegistry.drawBadge(g, cellBadges.get(1), cellX + 16, badgeY, 12);
                } else if (count <= 5) {
                    int stepX = (count == 3) ? 7 : (count == 4 ? 5 : 4);
                    for (int i = count - 1; i >= 0; i--) {
                        CalendarDayRegistry.drawBadge(g, cellBadges.get(i), cellX + 2 + i * stepX, badgeY, 12);
                    }
                } else {
                    for (int i = 2; i >= 0; i--) {
                        CalendarDayRegistry.drawBadge(g, cellBadges.get(i), cellX + 2 + i * 3, badgeY, 12);
                    }
                    drawOverflowPill(g, font, count - 3, cellX + 14, cellY + sz - 10, sz - 15, 9);
                }
            }
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();

        // 3. Slim vertical parchment scrollbar whenever month exceeds 6 rows
        if (layout.maxScrollY > 0) {
            int trackX = layout.scrollbarX();
            int trackH = gridBottom - gridTop;
            g.fill(trackX, gridTop, trackX + CalendarLayout.SCROLLBAR_W, gridBottom,
                    paper.isDarkSurface() ? 0x30FFFFFF : 0x22000000);
            int thumbH = Math.max(16, Math.round(trackH * (trackH / (float) Math.max(1, layout.fullGridH))));
            int thumbY = gridTop + Math.round((trackH - thumbH) * (float) (layout.scrollY / layout.maxScrollY));
            boolean hoverBar = mouseX >= trackX - 1 && mouseX <= trackX + CalendarLayout.SCROLLBAR_W + 1
                    && mouseY >= gridTop && mouseY < gridBottom;
            g.fill(trackX, thumbY, trackX + CalendarLayout.SCROLLBAR_W, thumbY + thumbH,
                    hoverBar ? paper.guiTodayBorder : paper.guiNavBorder);
            g.fill(trackX, thumbY, trackX + 1, thumbY + thumbH, 0x44FFFFFF);
        }
    }

    private static void drawOverflowPill(GuiGraphics g, Font font, int extraCount, int x, int y, int maxW, int h) {
        String text = extraCount > 99 ? "+99+" : ("+" + extraCount);
        var paper = CalendarTheme.paper();
        int bg = paper.isDarkSurface() ? 0xEE223044 : 0xEE5A3A1E;
        int border = paper.guiTodayBorder;
        int fg = 0xFFFFF7E6;

        int rawW = font.width(text);
        float scale = rawW > maxW - 3 ? Math.max(0.62f, (maxW - 3) / (float) rawW) : 0.78f;
        int pillW = Math.min(maxW, Math.max(11, Math.round(rawW * scale) + 4));
        int px = x + (maxW - pillW);

        g.fill(px, y, px + pillW, y + h, bg);
        CalendarTheme.drawRectBorder(g, px, y, pillW, h, border);

        float textW = rawW * scale;
        float textH = 7f * scale;
        float tx = px + (pillW - textW) * 0.5f;
        float ty = y + (h - textH) * 0.5f;
        g.pose().pushPose();
        g.pose().translate(tx, ty, 0f);
        g.pose().scale(scale, scale, 1f);
        g.drawString(font, text, 0, 0, fg, false);
        g.pose().popPose();
    }

    private static int rowTintFor(List<CalendarDayRegistry.RowPhase> phases, int row) {
        for (CalendarDayRegistry.RowPhase rp : phases) {
            if (row >= rp.startRow() && row <= rp.endRow()) return rp.rowTint();
        }
        return 0;
    }

    private static int prevMonthDayCount(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth) {
        if (viewMonth > 1) {
            List<MonthDef> cur = snap.monthsForYear(viewYear);
            if (viewMonth - 2 < cur.size()) return cur.get(viewMonth - 2).days();
        } else if (viewYear > 1) {
            List<MonthDef> prev = snap.monthsForYear(viewYear - 1);
            if (!prev.isEmpty()) return prev.get(prev.size() - 1).days();
        }
        return 30;
    }

    void renderHoverTooltip(GuiGraphics g, Font font, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, @Nullable CalendarSticker hoverSticker,
                            boolean suppressDayTooltip, int mouseX, int mouseY) {
        if (hoverSticker != null) {
            List<Component> lines = new ArrayList<>();
            String cap = hoverSticker.caption();
            if (cap != null && !cap.isBlank()) {
                lines.add(Component.literal(cap));
            } else {
                lines.add(Component.literal(StickerCatalog.displayNameFor(hoverSticker.textureId()))
                        .withStyle(ChatFormatting.WHITE));
            }
            if (hoverSticker.isPublic()) {
                lines.add(Component.translatable("gui.abouttime.sticker.public_badge").withStyle(ChatFormatting.AQUA));
            } else {
                lines.add(Component.translatable("gui.abouttime.sticker.private_badge").withStyle(ChatFormatting.GRAY));
            }
            if (!StickerCatalog.hasTexture(hoverSticker.textureId())) {
                String pack = hoverSticker.sourcePack();
                Component missing = (pack != null && !pack.isBlank())
                        ? Component.translatable("gui.abouttime.sticker.missing_art_from", pack)
                        : Component.translatable("gui.abouttime.sticker.missing_art");
                lines.add(missing.copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            return;
        }
        if (hoverNavTooltip != null) {
            g.renderTooltip(font, hoverNavTooltip, mouseX, mouseY);
            return;
        }
        if (hoverPhaseTooltip != null) {
            g.renderTooltip(font, hoverPhaseTooltip, mouseX, mouseY);
            return;
        }
        if (suppressDayTooltip || hoverDay < 0) return;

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

        Component phase = CalendarDayRegistry.phaseForDay(snap, viewYear, viewMonth, hoverDay);
        if (phase != null) {
            Season season = CalendarDayRegistry.seasonForViewedMonth(snap, viewYear, viewMonth);
            int rgb = CalendarDayRegistry.seasonAccentColor(season) & 0x00FFFFFF;
            lines.add(phase.copy().withStyle(s -> s.withColor(rgb)));
        }

        List<CalendarMarker> sorted = CalendarDayRegistry.resolvedMarkersForDay(snap, viewYear, viewMonth, hoverDay);
        boolean hasLunarEvent = CalendarDayRegistry.findLunarMarker(sorted) != null;

        long hoverWorldDay = snap.worldDayAtYearStart(viewYear) + snap.daysBeforeMonth(viewYear, viewMonth) + (hoverDay - 1);
        Component rel = CalendarDayRegistry.relativeDayLabel(hoverWorldDay - snap.worldDay());
        if (AboutTimeSettings.showMoonPhases() && !hasLunarEvent) {
            MoonPhase moon = MoonPhase.forDay(hoverWorldDay + moonAnchorShift(snap));
            lines.add(Component.literal(rel.getString() + " \u2022 " + moon.displayName().getString())
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(rel.copy().withStyle(ChatFormatting.GRAY));
        }

        if (CalendarClientStore.isFestiveHoliday()
                && snap.monthsForYear(viewYear).size() == 12
                && viewMonth == 12
                && hoverDay >= 24 && hoverDay <= 26) {
            lines.add(Component.literal("\u2744 ")
                    .append(Component.translatable("gui.abouttime.festive.holiday_greeting"))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }

        int shown = Math.min(TOOLTIP_MAX_EVENTS, sorted.size());
        boolean showDesc = sorted.size() <= 2;
        for (int i = 0; i < shown; i++) {
            CalendarMarker m = sorted.get(i);
            int rgb = m.color() & 0x00FFFFFF;
            lines.add(Component.literal("\u25CF ").withStyle(s -> s.withColor(rgb))
                    .append(m.titleComponent().copy().withStyle(ChatFormatting.WHITE)));
            if (showDesc && m.hasDescription()) {
                lines.add(Component.literal("  ").append(m.descriptionComponent().copy().withStyle(ChatFormatting.GRAY)));
            }
        }
        if (sorted.size() > TOOLTIP_MAX_EVENTS) {
            int rem = sorted.size() - TOOLTIP_MAX_EVENTS;
            lines.add(Component.translatableWithFallback(
                            "gui.abouttime.tooltip.more_events",
                            "+%s more \u2014 click day to view all", rem)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        } else if (sorted.size() > 2) {
            lines.add(Component.translatableWithFallback(
                            "gui.abouttime.tooltip.click_details",
                            "Click day to view details")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
    }

    private static long moonAnchorShift(CalendarClientStore.Snapshot snap) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) return 0L;
        return Math.floorDiv(mc.level.getDayTime(), 24000L) - snap.worldDay();
    }

    private static Component monthNameFor(CalendarClientStore.Snapshot snap, int viewYear, int idx) {
        List<MonthDef> yearMonths = snap.monthsForYear(viewYear);
        if (idx < 0 || idx >= yearMonths.size()) return Component.literal("?");
        return yearMonths.get(idx).commonName();
    }
}
