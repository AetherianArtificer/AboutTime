package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStamp;
import com.aetherianartificer.abouttime.calendar.CalendarStampActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStampClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStampSavedData;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class CalendarStampDrawer {
    private static final int PALETTE_W = 156, OPEN_OVERLAP = 4, TAB_W = 14, DRAWER_PAD = 7;
    private static final int TAB_H = 52, TAB_MARGIN = 1, DRAWER_ANIM_MS = 190, CONTENT_PAD = 6;
    private static final int LABEL_H = 11, CTRL_H = 16, SECTION_GAP = 7, GRID_TOP_PAD = 6, BOTTOM_PAD = 9, DELETE_GAP = 10;

    private final CalendarStampLayer layer = new CalendarStampLayer();
    private final CalendarStampPalette palette = new CalendarStampPalette();
    private final List<CalendarLayout.HitRect> paletteHits = new ArrayList<>();

    private boolean open = false;
    private int selectedPaletteIndex = -1;
    @Nullable private UUID selectedStampId = null;
    @Nullable private EditBox captionBox;
    private boolean newStampPublic = false;

    private int paletteX, paletteY, paletteH, paletteXOpen, paletteXClosed;
    private float anim = 0f, ease = 0f;
    private long animLastMs = 0L;
    private boolean interactive = false;
    private int tabX, tabY, tabW, tabH;
    private int drGridTop, drGridBottom, drDividerY, drCaptionLabelY, drCaptionBoxY, drVisLabelY, drVisToggleY, drDeleteY;
    private boolean hoverVisibilityInfo = false;

    @Nullable CalendarStamp hoverStamp() { return layer.hoverStamp; }

    int reserveWidth() {
        return StampCatalog.list().isEmpty() ? 0 : (PALETTE_W - OPEN_OVERLAP + TAB_W + 4);
    }

    void init(Font font, CalendarLayout layout) {
        StampCatalog.refresh();
        // Not registered via Screen.addWidget: renders in scaled virtual coords, so events are forwarded manually.
        captionBox = new EditBox(font, 0, 0, innerWidth(), 16, Component.translatable("gui.abouttime.stamp.caption"));
        captionBox.setMaxLength(CalendarStampSavedData.MAX_CAPTION_LEN);
        captionBox.visible = open;
        relayout(layout);
    }

    void relayout(CalendarLayout layout) {
        paletteXOpen = layout.calRight() - OPEN_OVERLAP;
        paletteXClosed = layout.calRight() - PALETTE_W - 2;
        paletteX = open ? paletteXOpen : paletteXClosed;
        paletteY = layout.calTop();
        paletteH = Math.max(120, layout.calBottom() - layout.calTop());

        int y = (paletteY + paletteH - DRAWER_PAD) - BOTTOM_PAD;
        if (selectedStampId != null) { drDeleteY = y - CTRL_H; y = drDeleteY - DELETE_GAP; }
        drVisToggleY = y - CTRL_H;
        drVisLabelY = drVisToggleY - 2 - LABEL_H;
        drCaptionBoxY = drVisLabelY - SECTION_GAP - 16;
        drCaptionLabelY = drCaptionBoxY - 2 - LABEL_H;
        drDividerY = drCaptionLabelY - SECTION_GAP;
        drGridTop = paletteY + DRAWER_PAD + GRID_TOP_PAD;
        drGridBottom = drDividerY - SECTION_GAP;
        if (captionBox != null) { captionBox.setPosition(innerLeft(), drCaptionBoxY); captionBox.setWidth(innerWidth()); }
    }

    void beginFrame(CalendarLayout layout) {
        boolean haveStamps = !StampCatalog.list().isEmpty();
        if (!haveStamps && open) setOpen(false, layout);
        paletteHits.clear();
        palette.resetFrame();
        layer.resetFrame();
        hoverVisibilityInfo = false;

        updateAnim();
        ease = anim * anim * (3f - 2f * anim);
        paletteX = Math.round(paletteXClosed + (paletteXOpen - paletteXClosed) * ease);
        interactive = open && anim > 0.999f;
        if (captionBox != null) captionBox.visible = haveStamps && anim > 0.0015f;
    }

    void renderBody(GuiGraphics g, Font font, CalendarLayout layout, int vmx, int vmy, float partialTick) {
        if (StampCatalog.list().isEmpty() || anim <= 0.0015f) return;
        if (captionBox != null) captionBox.setX(innerLeft());

        CalendarTheme.drawPlankBox(g, layout.uiScale, paletteX, paletteY, PALETTE_W, paletteH);
        CalendarTheme.nineSliceMap(g, paletteX + DRAWER_PAD, paletteY + DRAWER_PAD,
                PALETTE_W - 2 * DRAWER_PAD, paletteH - 2 * DRAWER_PAD);

        int cl = innerLeft(), iw = innerWidth();
        List<StampCatalog.Entry> list = StampCatalog.list();
        if (list.isEmpty()) {
            CalendarTheme.drawCentered(g, font, Component.translatable("gui.abouttime.stamp.no_packs"),
                    paletteX + PALETTE_W / 2, drGridTop + 6, CalendarTheme.DRAWER_TEXT);
        } else {
            int highlight = selectedPaletteIndex;
            if (selectedStampId != null) {
                CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
                highlight = s != null ? CalendarStampPalette.indexOf(s.textureId()) : -1;
            }
            palette.render(g, layout.uiScale, list, cl, iw, drGridTop, drGridBottom, highlight, vmx, vmy);
        }

        g.fill(cl, drDividerY, cl + iw, drDividerY + 1, CalendarTheme.CELL_BORDER);
        g.drawString(font, Component.translatable("gui.abouttime.stamp.caption"), cl, drCaptionLabelY, CalendarTheme.DRAWER_TEXT, false);
        if (captionBox != null) captionBox.render(g, vmx, vmy, partialTick);

        Component visLabel = Component.translatable("gui.abouttime.stamp.visibility");
        g.drawString(font, visLabel, cl, drVisLabelY, CalendarTheme.DRAWER_TEXT, false);
        if (vmx >= cl && vmx < cl + font.width(visLabel) && vmy >= drVisLabelY && vmy < drVisLabelY + LABEL_H) {
            hoverVisibilityInfo = true;
        }
        boolean pub = effectiveVisibilityPublic();
        int half = iw / 2;
        CalendarTheme.drawParchmentButton(g, font, cl, drVisToggleY, half, CTRL_H,
                Component.translatable("gui.abouttime.stamp.private").getString(), vmx, vmy, !pub);
        CalendarTheme.drawParchmentButton(g, font, cl + half, drVisToggleY, iw - half, CTRL_H,
                Component.translatable("gui.abouttime.stamp.public").getString(), vmx, vmy, pub);
        paletteHits.add(new CalendarLayout.HitRect(cl, drVisToggleY, half, CTRL_H, () -> setVisibility(false)));
        paletteHits.add(new CalendarLayout.HitRect(cl + half, drVisToggleY, iw - half, CTRL_H, () -> setVisibility(true)));

        if (selectedStampId != null) {
            CalendarStamp sel = CalendarStampClientStore.byId(selectedStampId);
            CalendarTheme.drawParchmentButton(g, font, cl, drDeleteY, iw, CTRL_H,
                    Component.translatable("gui.abouttime.stamp.delete").getString(), vmx, vmy, false);
            if (sel != null && CalendarStampLayer.canEditLocal(sel)) {
                paletteHits.add(new CalendarLayout.HitRect(cl, drDeleteY, iw, CTRL_H, () -> deleteSelected(layout)));
            }
        }
        if (!interactive) { paletteHits.clear(); palette.clearHits(); }
    }

    void renderTab(GuiGraphics g, Font font, CalendarLayout layout, int vmx, int vmy) {
        if (StampCatalog.list().isEmpty()) return;
        tabW = TAB_W;
        tabH = Math.min(TAB_H, layout.calBottom() - layout.calTop());
        int closedX = layout.calRight() + TAB_MARGIN;
        tabX = Math.round(closedX + ((paletteXOpen + PALETTE_W) - closedX) * ease);
        tabY = layout.calTop() + (layout.calBottom() - layout.calTop() - tabH) / 2;

        boolean hover = vmx >= tabX && vmx < tabX + tabW && vmy >= tabY && vmy < tabY + tabH;
        g.fill(tabX + 1, tabY + 2, tabX + tabW + 1, tabY + tabH + 1, 0x50000000);
        g.fill(tabX, tabY, tabX + tabW, tabY + tabH, open ? CalendarTheme.TODAY_FILL : (hover ? CalendarTheme.NAV_BG_HOVER : CalendarTheme.NAV_BG));
        CalendarTheme.drawRectBorder(g, tabX, tabY, tabW, tabH, open ? CalendarTheme.TODAY_BORDER : CalendarTheme.NAV_BORDER);
        g.fill(tabX + tabW - 1, tabY + 1, tabX + tabW, tabY + tabH - 1, 0x30FFFFFF);

        String s = Component.translatable("gui.abouttime.button.stamp").getString();
        g.pose().pushPose();
        g.pose().translate(tabX + tabW / 2f, tabY + tabH / 2f, 0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(90f));
        g.drawString(font, s, -font.width(s) / 2, -font.lineHeight / 2, CalendarTheme.TEXT_NAV, false);
        g.pose().popPose();
    }

    void renderGridStamps(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                          int viewYear, int viewMonth, int vmx, int vmy) {
        layer.render(g, font, layout, snap, viewYear, viewMonth, selectedStampId, vmx, vmy);
    }

    void renderGhostAndTooltips(GuiGraphics g, Font font, CalendarLayout layout, int mouseX, int mouseY) {
        if (open && selectedStampId == null && !layer.isDragging() && selectedPaletteIndex >= 0) {
            List<StampCatalog.Entry> list = StampCatalog.list();
            double vmx = mouseX / layout.uiScale, vmy = mouseY / layout.uiScale;
            if (selectedPaletteIndex < list.size() && !isInPanel(vmx, vmy) && layout.isOverGrid(vmx, vmy)) {
                int size = Math.max(8, Math.round(CalendarTheme.STAMP_SIZE * layout.uiScale));
                g.setColor(1f, 1f, 1f, 0.75f);
                g.blit(list.get(selectedPaletteIndex).texture(), mouseX - size / 2, mouseY - size / 2,
                        size, size, 0f, 0f, size, size, size, size);
                g.setColor(1f, 1f, 1f, 1f);
            }
        }
        if (interactive && palette.hoverIndex >= 0 && palette.hoverIndex < StampCatalog.list().size()) {
            g.renderTooltip(font, Component.literal(StampCatalog.list().get(palette.hoverIndex).displayName()), mouseX, mouseY);
        }
        if (interactive && hoverVisibilityInfo) {
            g.renderTooltip(font, font.split(Component.translatable("gui.abouttime.stamp.visibility.tooltip"), 180), mouseX, mouseY);
        }
    }

    boolean handleScroll(double vmx, double vmy, double delta) {
        if (!interactive || !isInPanel(vmx, vmy)) return false;
        palette.scrollBy((int) (delta * 16.0));
        return true;
    }

    boolean handleClick(CalendarLayout layout, double vmx, double vmy, int button) {
        if (button == 1 && open) {
            if (selectedStampId != null) { deselect(layout); return true; }
            if (selectedPaletteIndex >= 0) { selectedPaletteIndex = -1; return true; }
            return false;
        }
        if (button != 0) return false;
        if (tabW > 0 && !StampCatalog.list().isEmpty()
                && vmx >= tabX && vmx < tabX + tabW && vmy >= tabY && vmy < tabY + tabH) {
            setOpen(!open, layout);
            return true;
        }
        for (CalendarLayout.HitRect h : paletteHits) {
            if (h.contains(vmx, vmy)) { h.action().run(); return true; }
        }
        if (interactive) {
            if (captionBox != null && captionBox.visible && inBounds(captionBox, vmx, vmy)) {
                captionBox.setFocused(true); captionBox.mouseClicked(vmx, vmy, button); return true;
            }
            if (captionBox != null) captionBox.setFocused(false);
            int hitIdx = palette.hitTest(vmx, vmy);
            if (hitIdx >= 0) { onThumbClick(hitIdx); return true; }
            if (isInPanel(vmx, vmy)) return true;
        }
        return false;
    }

    boolean handleGridClick(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, double vx, double vy) {
        if (!open) return false;
        CalendarStamp hit = layer.topStampAt(layout, snap, viewYear, viewMonth, vx, vy);
        if (hit != null) {
            select(hit, layout);
            if (CalendarStampLayer.canEditLocal(hit)) layer.beginDrag(layout, snap, viewYear, viewMonth, hit, vx, vy);
            return true;
        }
        if (selectedStampId != null) { deselect(layout); return true; }
        if (selectedPaletteIndex >= 0) placeAt(layout, snap, viewYear, viewMonth, vx, vy);
        return true;
    }

    boolean handleDrag(CalendarLayout layout, double mx, double my, int button, double dx, double dy) {
        return layer.handleDrag(layout, mx, my, button, dx, dy);
    }

    boolean handleRelease(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                          int viewYear, int viewMonth, double mx, double my, int button) {
        return layer.handleRelease(layout, snap, viewYear, viewMonth, mx, my, button);
    }

    boolean handleKey(int key, int scan, int mods) {
        if (captionBox == null || !captionBox.isFocused()) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            commitCaptionEdit(); captionBox.setFocused(false); return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { captionBox.setFocused(false); return true; }
        return captionBox.keyPressed(key, scan, mods) || captionBox.canConsumeInput();
    }

    boolean handleChar(char c, int mods) {
        return captionBox != null && captionBox.isFocused() && captionBox.charTyped(c, mods);
    }

    void commitCaptionEdit() {
        if (selectedStampId == null || captionBox == null) return;
        CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
        if (s != null && CalendarStampLayer.canEditLocal(s) && !captionBox.getValue().equals(s.caption())) {
            CalendarStampLayer.sendAction(CalendarStampActionC2SPayload.edit(
                    selectedStampId, "", "", captionBox.getValue(), s.isPublic()));
        }
    }

    private void setOpen(boolean on, CalendarLayout layout) {
        open = on;
        if (on) {
            StampCatalog.refresh();
        } else {
            commitCaptionEdit();
            selectedStampId = null; selectedPaletteIndex = -1; layer.cancelDrag();
            if (captionBox != null) { captionBox.setFocused(false); captionBox.setValue(""); }
        }
        relayout(layout);
    }

    private void select(CalendarStamp s, CalendarLayout layout) {
        commitCaptionEdit();
        selectedStampId = s.id();
        if (captionBox != null) captionBox.setValue(s.caption());
        selectedPaletteIndex = -1;
        relayout(layout);
    }

    private void deselect(CalendarLayout layout) {
        commitCaptionEdit();
        selectedStampId = null; selectedPaletteIndex = -1;
        relayout(layout);
    }

    private void deleteSelected(CalendarLayout layout) {
        if (selectedStampId == null) return;
        CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
        if (s != null && CalendarStampLayer.canEditLocal(s)) {
            CalendarStampLayer.sendAction(CalendarStampActionC2SPayload.remove(selectedStampId));
        }
        selectedStampId = null;
        relayout(layout);
    }

    private void onThumbClick(int index) {
        List<StampCatalog.Entry> list = StampCatalog.list();
        if (index < 0 || index >= list.size()) return;
        if (selectedStampId != null) {
            CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
            if (s != null && CalendarStampLayer.canEditLocal(s)) {
                StampCatalog.Entry e = list.get(index);
                CalendarStampLayer.sendAction(CalendarStampActionC2SPayload.edit(
                        selectedStampId, e.textureId(), e.sourcePack(),
                        captionBox != null ? captionBox.getValue() : s.caption(), s.isPublic()));
            }
            return;
        }
        selectedPaletteIndex = (index == selectedPaletteIndex) ? -1 : index;
    }

    private void placeAt(CalendarLayout layout, CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, double vx, double vy) {
        int day = layout.dayAtPoint(snap, viewYear, viewMonth, vx, vy);
        List<StampCatalog.Entry> list = StampCatalog.list();
        if (day < 0 || selectedPaletteIndex < 0 || selectedPaletteIndex >= list.size()) return;
        int[] cell = layout.cellRoot(snap, viewYear, viewMonth, day);
        if (cell == null) return;
        StampCatalog.Entry e = list.get(selectedPaletteIndex);
        CalendarStampLayer.sendAction(CalendarStampActionC2SPayload.place(
                e.textureId(), e.sourcePack(), captionBox != null ? captionBox.getValue() : "",
                viewYear, viewMonth, day,
                (float) (vx - cell[0] - CalendarTheme.STAMP_SIZE / 2.0),
                (float) (vy - cell[1] - CalendarTheme.STAMP_SIZE / 2.0), newStampPublic));
    }

    private boolean effectiveVisibilityPublic() {
        if (selectedStampId != null) {
            CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
            if (s != null) return s.isPublic();
        }
        return newStampPublic;
    }

    private void setVisibility(boolean pub) {
        if (selectedStampId != null) {
            CalendarStamp s = CalendarStampClientStore.byId(selectedStampId);
            if (s != null && CalendarStampLayer.canEditLocal(s) && s.isPublic() != pub) {
                CalendarStampLayer.sendAction(CalendarStampActionC2SPayload.edit(
                        selectedStampId, "", "", captionBox != null ? captionBox.getValue() : s.caption(), pub));
            }
        } else {
            newStampPublic = pub;
        }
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

    private int innerLeft() { return paletteX + DRAWER_PAD + CONTENT_PAD; }
    private int innerWidth() { return PALETTE_W - 2 * (DRAWER_PAD + CONTENT_PAD); }
    private boolean isInPanel(double vx, double vy) {
        return open && vx >= paletteX && vx < paletteX + PALETTE_W && vy >= paletteY && vy < paletteY + paletteH;
    }

    private static boolean inBounds(AbstractWidget w, double mx, double my) {
        return mx >= w.getX() && mx < w.getX() + w.getWidth() && my >= w.getY() && my < w.getY() + w.getHeight();
    }
}
