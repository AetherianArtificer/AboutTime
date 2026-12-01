package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CalendarScreen extends Screen implements CalendarGridRenderer.NavCallbacks {

    private int viewYear = 1;
    private int viewMonth = 1;
    private final CalendarLayout layout = new CalendarLayout();
    private final CalendarGridRenderer grid = new CalendarGridRenderer();
    private final CalendarStampDrawer drawer = new CalendarStampDrawer();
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
    }

    private void relayout() {
        layout.relayout(width, height, font, CalendarClientStore.get(), viewYear, viewMonth, drawer.reserveWidth());
        if (backButton != null) {
            backButton.setPosition(6, Math.round(layout.calBottom() * layout.uiScale) - 20);
        }
        drawer.relayout(layout);
    }

    @Override
    public void shiftYear(int delta) {
        viewYear = Math.max(1, viewYear + delta);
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
        relayout();
    }

    @Override
    public void jumpToToday() {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;
        viewYear = snap.year();
        viewMonth = Math.max(1, snap.monthIndex());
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
        if (drawer.handleScroll(vmx, vmy, delta)) return true;
        return layout.isOverGrid(vmx, vmy) && layout.scrollGrid(delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double vmx = mx / layout.uiScale;
        double vmy = my / layout.uiScale;
        if (drawer.handleClick(layout, vmx, vmy, button)) return true;
        if (button == 0) {
            for (CalendarLayout.HitRect h : hits) {
                if (h.contains(vmx, vmy)) { h.action().run(); return true; }
            }
            CalendarClientStore.Snapshot snap = CalendarClientStore.get();
            if (snap != null && layout.isOverGrid(vmx, vmy)
                    && drawer.handleGridClick(layout, snap, viewYear, viewMonth, vmx, vmy)) {
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return drawer.handleDrag(layout, mx, my, button, dx, dy) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return drawer.handleRelease(layout, CalendarClientStore.get(), viewYear, viewMonth, mx, my, button)
                || super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return drawer.handleKey(key, scan, mods) || super.keyPressed(key, scan, mods);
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

        int vmx = Math.round(mouseX / layout.uiScale);
        int vmy = Math.round(mouseY / layout.uiScale);

        g.pose().pushPose();
        g.pose().scale(layout.uiScale, layout.uiScale, 1f);

        drawer.renderBody(g, font, layout, vmx, vmy, partialTick);
        grid.renderFrame(g, layout);

        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) {
            CalendarTheme.drawCentered(g, font, Component.translatable("gui.abouttime.no_data"),
                    layout.panelX + layout.panelW / 2, layout.panelY + layout.panelH / 2 - 4, CalendarTheme.TEXT_DAY);
            drawer.renderTab(g, font, layout, vmx, vmy);
            g.pose().popPose();
            return;
        }

        grid.renderHeader(g, font, layout, snap, viewYear, viewMonth, vmx, vmy, hits, this);
        grid.renderTodayButton(g, font, layout, snap, viewYear, viewMonth, vmx, vmy, hits, this);
        grid.renderWeekdays(g, font, layout, snap);
        grid.renderCells(g, font, layout, snap, viewYear, viewMonth, vmx, vmy);
        drawer.renderGridStamps(g, font, layout, snap, viewYear, viewMonth, vmx, vmy);
        drawer.renderTab(g, font, layout, vmx, vmy);
        g.pose().popPose();

        drawer.renderGhostAndTooltips(g, font, layout, mouseX, mouseY);
        grid.renderHoverTooltip(g, font, snap, viewYear, viewMonth, drawer.hoverStamp(), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
