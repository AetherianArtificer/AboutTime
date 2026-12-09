package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class CalendarScreen extends Screen implements CalendarGridRenderer.NavCallbacks, CalendarDayDrawer.Callbacks {

    private int viewYear = 1;
    private int viewMonth = 1;
    private final CalendarLayout layout = new CalendarLayout();
    private final CalendarGridRenderer grid = new CalendarGridRenderer();
    private final CalendarStickerDrawer drawer = new CalendarStickerDrawer();
    private final CalendarDayDrawer dayDrawer = new CalendarDayDrawer();
    private final List<CalendarLayout.HitRect> hits = new ArrayList<>();
    @Nullable private Button backButton;

    public CalendarScreen() {
        super(Component.translatable("gui.abouttime.title"));
    }

    @Override
    protected void init() {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap != null) {
            viewYear = snap.year();
            viewMonth = Math.max(1, snap.monthIndex());
        }
        backButton = Button.builder(Component.translatable("gui.abouttime.back"), b -> onClose())
                .bounds(6, 0, 60, 20)
                .build();
        addRenderableWidget(backButton);
        relayout();
        drawer.init(font, layout);
        if (snap != null) {
            layout.scrollToDay(snap, viewYear, viewMonth, snap.dayOfMonth());
        }
    }

    private void relayout() {
        int reserve = Math.max(drawer.reserveWidth(), dayDrawer.reserveWidth());
        layout.relayout(width, height, font, CalendarClientStore.get(), viewYear, viewMonth, reserve);
        if (backButton != null) {
            backButton.setPosition(6, Math.round(layout.calBottom() * layout.uiScale) - 20);
        }
        drawer.relayout(layout);
        dayDrawer.relayout(layout);
    }

    /** Programmatically focuses a date and slides open its Day Agenda panel. */
    public void openDayAgenda(int year, int month, int day) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;
        viewYear = Math.max(1, year);
        List<MonthDef> months = snap.monthsForYear(viewYear);
        if (months.isEmpty()) return;
        viewMonth = Math.max(1, Math.min(month, months.size()));
        int clampedDay = Math.max(1, Math.min(day, months.get(viewMonth - 1).days()));
        drawer.closeDrawer(layout);
        relayout();
        layout.scrollToDay(snap, viewYear, viewMonth, clampedDay);
        dayDrawer.openDay(viewYear, viewMonth, clampedDay, layout);
    }

    @Override
    public void shiftYear(int delta) {
        viewYear = Math.max(1, viewYear + delta);
        layout.resetScroll();
        relayout();
    }

    @Override
    public void shiftMonth(int delta) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null || snap.months().isEmpty()) return;
        int monthCount = snap.monthsForYear(viewYear).size();
        if (monthCount == 0) return;
        int next = viewMonth + delta;
        while (next < 1) {
            viewYear = Math.max(1, viewYear - 1);
            int prev = snap.monthsForYear(viewYear).size();
            if (prev <= 0) break;
            next += prev;
            monthCount = prev;
        }
        while (next > monthCount) {
            next -= monthCount;
            viewYear++;
            monthCount = snap.monthsForYear(viewYear).size();
            if (monthCount <= 0) break;
        }
        viewMonth = next;
        layout.resetScroll();
        relayout();
    }

    @Override
    public void jumpToToday() {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;
        viewYear = snap.year();
        viewMonth = Math.max(1, snap.monthIndex());
        layout.resetScroll();
        relayout();
        layout.scrollToDay(snap, viewYear, viewMonth, snap.dayOfMonth());
    }

    @Override
    public void stepDay(int delta) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null || !dayDrawer.isOpen()) return;
        int y = dayDrawer.selectedYear();
        int m = dayDrawer.selectedMonth();
        int d = dayDrawer.selectedDay() + delta;

        List<MonthDef> curMonths = snap.monthsForYear(y);
        if (curMonths.isEmpty()) return;
        m = Math.max(1, Math.min(m, curMonths.size()));

        if (d < 1) {
            if (m > 1) {
                m--;
                d = curMonths.get(m - 1).days();
            } else if (y > 1) {
                y--;
                List<MonthDef> prevYearMonths = snap.monthsForYear(y);
                if (prevYearMonths.isEmpty()) return;
                m = prevYearMonths.size();
                d = prevYearMonths.get(m - 1).days();
            } else {
                d = 1;
            }
        } else {
            int maxD = curMonths.get(m - 1).days();
            if (d > maxD) {
                d = 1;
                if (m < curMonths.size()) {
                    m++;
                } else {
                    y++;
                    m = 1;
                }
            }
        }

        boolean monthChanged = (y != viewYear || m != viewMonth);
        viewYear = y;
        viewMonth = m;
        if (monthChanged) {
            layout.resetScroll();
            relayout();
        }
        dayDrawer.setDay(y, m, d, layout);
        layout.scrollToDay(snap, viewYear, viewMonth, d);
    }

    @Override
    public void openStickers() {
        dayDrawer.close(layout);
        drawer.openDrawer(layout);
    }

    @Override
    public void onStateChanged() {
        relayout();
    }

    //? if >=1.21 {
    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        return handleScroll(mx, my, dy) || super.mouseScrolled(mx, my, dx, dy);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        return handleScroll(mx, my, delta) || super.mouseScrolled(mx, my, delta);
    }
    *///?}

    private boolean handleScroll(double mx, double my, double delta) {
        double vmx = mx / layout.uiScale;
        double vmy = my / layout.uiScale;
        if (dayDrawer.handleScroll(vmx, vmy, delta)) return true;
        if (drawer.handleScroll(vmx, vmy, delta)) return true;
        return layout.isOverGridAreaOrGutter(vmx, vmy) && layout.scrollGrid(delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double vmx = mx / layout.uiScale;
        double vmy = my / layout.uiScale;
        if (drawer.handleClick(layout, vmx, vmy, button)) {
            if (drawer.isOpen()) {
                dayDrawer.close(layout);
            }
            return true;
        }
        if (dayDrawer.handleClick(vmx, vmy, button)) {
            return true;
        }
        if (button == 0) {
            for (CalendarLayout.HitRect h : hits) {
                if (h.contains(vmx, vmy)) { h.action().run(); return true; }
            }
            CalendarClientStore.Snapshot snap = CalendarClientStore.get();
            if (snap != null && layout.isOverGrid(vmx, vmy)) {
                if (drawer.isOpen() && drawer.handleGridClick(layout, snap, viewYear, viewMonth, vmx, vmy)) {
                    return true;
                }
                int clickedDay = layout.dayAtPoint(snap, viewYear, viewMonth, vmx, vmy);
                if (clickedDay > 0) {
                    dayDrawer.toggleDay(viewYear, viewMonth, clickedDay, layout);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return dayDrawer.handleDrag(layout, mx, my, button)
                || drawer.handleDrag(layout, mx, my, button, dx, dy)
                || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return dayDrawer.handleRelease(button)
                || drawer.handleRelease(layout, CalendarClientStore.get(), viewYear, viewMonth, mx, my, button)
                || super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (drawer.handleKey(key, scan, mods)) return true;
        if (!drawer.isEditingCaption()) {
            if (key == GLFW.GLFW_KEY_ESCAPE && dayDrawer.isOpen()) {
                dayDrawer.close(layout);
                return true;
            }
            boolean shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A) {
                if (shift) shiftYear(-1); else shiftMonth(-1);
                return true;
            }
            if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) {
                if (shift) shiftYear(1); else shiftMonth(1);
                return true;
            }
            if (key == GLFW.GLFW_KEY_T) {
                jumpToToday();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        return drawer.handleChar(c, mods) || super.charTyped(c, mods);
    }

    @Override
    public void removed() {
        drawer.commitCaptionEdit();
        super.removed();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        //? if <1.21 {
        /*renderBackground(g);
        *///?}
        super.render(g, mouseX, mouseY, partialTick);
        hits.clear();
        grid.resetHover();
        drawer.beginFrame(layout);
        dayDrawer.beginFrame();

        if (CalendarClientStore.isFestiveHoliday()) {
            CalendarTheme.drawFestiveSnowfall(g, width, height);
        }

        int vmx = Math.round(mouseX / layout.uiScale);
        int vmy = Math.round(mouseY / layout.uiScale);

        g.pose().pushPose();
        g.pose().scale(layout.uiScale, layout.uiScale, 1f);

        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        drawer.renderBody(g, font, layout, vmx, vmy, partialTick);
        if (snap != null) {
            dayDrawer.render(g, font, layout, snap, vmx, vmy, this);
        }
        grid.renderFrame(g, layout);

        if (snap == null) {
            CalendarTheme.drawCentered(g, font, Component.translatable("gui.abouttime.no_data"),
                    layout.panelX + layout.panelW / 2, layout.panelY + layout.panelH / 2 - 4, CalendarTheme.TEXT_DAY);
            drawer.renderTab(g, font, layout, layout.calRight(), vmx, vmy);
            g.pose().popPose();
            return;
        }

        grid.renderHeader(g, font, layout, snap, viewYear, viewMonth, vmx, vmy, hits, this);
        grid.renderTodayButton(g, font, layout, snap, viewYear, viewMonth, vmx, vmy, hits, this);
        grid.renderMoonFooter(g, font, layout, snap);
        grid.renderWeekdays(g, font, layout, snap);
        grid.renderCells(g, font, layout, snap, viewYear, viewMonth, dayDrawer, vmx, vmy, hits, this);
        drawer.renderGridStickers(g, font, layout, snap, viewYear, viewMonth, vmx, vmy);
        drawer.renderTab(g, font, layout, dayDrawer.animatedRightEdge(layout), vmx, vmy);
        g.pose().popPose();

        drawer.renderGhostAndTooltips(g, font, layout, mouseX, mouseY);
        grid.renderHoverTooltip(g, font, snap, viewYear, viewMonth, drawer.hoverSticker(),
                drawer.isOverDrawer(vmx, vmy) || dayDrawer.isOverDrawer(vmx, vmy), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
