package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.CalendarStickerActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSavedData;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class CalendarStickerDrawer {
    private static final int PALETTE_W = 160, OPEN_OVERLAP = 4, TAB_W = 15, DRAWER_PAD = 7;
    private static final int TAB_H = 60, TAB_MARGIN = 1, DRAWER_ANIM_MS = 190, CONTENT_PAD = 6;
    private static final int LABEL_H = 10, CTRL_H = 18, PACK_MULTI_H = 15, SECTION_GAP = 6, GRID_TOP_PAD = 6, BOTTOM_PAD = 8;
    private static final int CAPTION_H = 17, PREVIEW_H = 16;

    private record PackChipRect(int x, int y, int w, int h, String pack) {}

    private final CalendarStickerLayer layer = new CalendarStickerLayer();
    private final CalendarStickerPalette palette = new CalendarStickerPalette();
    private final List<CalendarLayout.HitRect> paletteHits = new ArrayList<>();

    private boolean open = false;
    private int selectedPaletteIndex = -1;
    @Nullable private UUID selectedStickerId = null;
    @Nullable private EditBox captionBox;
    @Nullable private Font cachedFont;
    private boolean newStickerPublic = false;

    private int paletteX, paletteY, paletteH, paletteXOpen, paletteXClosed;
    private float anim = 0f, ease = 0f;
    private long animLastMs = 0L;
    private boolean interactive = false;
    private int tabX, tabY, tabW, tabH;
    private int drGridTop, drGridBottom, drDividerY, drInspectorTop;
    private int drCaptionBoxY, drVisLabelY, drVisToggleY, drDeleteY;
    private boolean hoverVisibilityInfo = false;
    @Nullable private String hoverPackTooltip = null;

    @Nullable CalendarSticker hoverSticker() { return layer.hoverSticker; }
    boolean isOpen() { return open; }
    boolean isEditingCaption() { return captionBox != null && captionBox.isFocused(); }
    void openDrawer(CalendarLayout layout) { setOpen(true, layout); }
    void closeDrawer(CalendarLayout layout) { setOpen(false, layout); }

    int reserveWidth() {
        return !StickerCatalog.hasAnyPack() ? 0 : (PALETTE_W - OPEN_OVERLAP + TAB_W + 4);
    }

    void init(Font font, CalendarLayout layout) {
        this.cachedFont = font;
        StickerCatalog.refresh();
        captionBox = new EditBox(font, 0, 0, innerWidth() - 6, CAPTION_H - 4,
                Component.translatable("gui.abouttime.sticker.caption"));
        captionBox.setMaxLength(CalendarStickerSavedData.MAX_CAPTION_LEN);
        captionBox.setBordered(false);
        captionBox.setHint(Component.translatable("gui.abouttime.sticker.caption_hint"));
        captionBox.visible = false;
        relayout(layout);
    }

    private boolean hasInspectorContext() {
        return selectedStickerId != null || selectedPaletteIndex >= 0;
    }

    private boolean isEditingOwned() {
        if (selectedStickerId == null) return selectedPaletteIndex >= 0;
        CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
        return s != null && CalendarStickerLayer.canEditLocal(s);
    }

    void relayout(CalendarLayout layout) {
        paletteXOpen = layout.calRight() - OPEN_OVERLAP;
        paletteXClosed = layout.calRight() - PALETTE_W - 2;
        paletteX = open ? paletteXOpen : paletteXClosed;
        paletteY = layout.calTop();
        paletteH = Math.max(140, layout.calBottom() - layout.calTop());

        int bottomY = (paletteY + paletteH - DRAWER_PAD) - BOTTOM_PAD;
        boolean selectedExisting = selectedStickerId != null;
        boolean editable = isEditingOwned();

        if (selectedExisting && editable) {
            drDeleteY = bottomY - CTRL_H;
            drVisToggleY = drDeleteY - SECTION_GAP - CTRL_H;
            drVisLabelY = drVisToggleY - 2 - LABEL_H;
            drCaptionBoxY = drVisLabelY - SECTION_GAP - CAPTION_H;
            drInspectorTop = drCaptionBoxY - 3 - PREVIEW_H;
        } else if (selectedExisting) {
            // Read-only view of another player's shared sticker
            drDeleteY = bottomY;
            drVisToggleY = bottomY;
            drVisLabelY = bottomY - LABEL_H;
            drCaptionBoxY = drVisLabelY - 22;
            drInspectorTop = drCaptionBoxY - 3 - PREVIEW_H;
        } else if (selectedPaletteIndex >= 0) {
            drDeleteY = bottomY;
            drVisToggleY = bottomY - CTRL_H;
            drVisLabelY = drVisToggleY - 2 - LABEL_H;
            drCaptionBoxY = drVisLabelY - SECTION_GAP - CAPTION_H;
            drInspectorTop = drCaptionBoxY - 3 - PREVIEW_H;
        } else {
            // Clean idle state: compact prompt + default Private/Public toggle
            drDeleteY = bottomY;
            drVisToggleY = bottomY - CTRL_H;
            drVisLabelY = drVisToggleY - 2 - LABEL_H;
            drCaptionBoxY = drVisLabelY;
            drInspectorTop = drVisLabelY - SECTION_GAP - 22;
        }

        drDividerY = drInspectorTop - SECTION_GAP;
        int packBarH = computePackBarHeight(cachedFont, innerWidth());
        drGridTop = paletteY + DRAWER_PAD + GRID_TOP_PAD + packBarH;
        drGridBottom = Math.max(drGridTop + 32, drDividerY - SECTION_GAP);

        if (captionBox != null) {
            captionBox.setPosition(innerLeft() + 4, drCaptionBoxY + 4);
            captionBox.setWidth(innerWidth() - 8);
        }
    }

    void beginFrame(CalendarLayout layout) {
        boolean havePacks = StickerCatalog.hasAnyPack();
        if (!havePacks && open) setOpen(false, layout);
        paletteHits.clear();
        palette.resetFrame();
        layer.resetFrame();
        hoverVisibilityInfo = false;
        hoverPackTooltip = null;

        updateAnim();
        ease = anim * anim * (3f - 2f * anim);
        paletteX = Math.round(paletteXClosed + (paletteXOpen - paletteXClosed) * ease);
        interactive = open && anim > 0.999f;
        if (captionBox != null) {
            boolean showCaption = havePacks && anim > 0.0015f && hasInspectorContext() && isEditingOwned();
            captionBox.visible = showCaption;
            if (!showCaption && captionBox.isFocused()) captionBox.setFocused(false);
        }
    }

    void renderBody(GuiGraphics g, Font font, CalendarLayout layout, int vmx, int vmy, float partialTick) {
        if (!StickerCatalog.hasAnyPack() || anim <= 0.0015f) return;
        if (captionBox != null) {
            captionBox.setX(innerLeft() + 4);
            captionBox.setTextColor(CalendarTheme.paper().guiTextDay);
            captionBox.setTextColorUneditable(CalendarTheme.paper().guiTextDayDim);
        }

        CalendarTheme.drawPlankBox(g, layout.uiScale, paletteX, paletteY, PALETTE_W, paletteH);
        CalendarTheme.drawPaperSurface(g, layout.uiScale, paletteX + DRAWER_PAD, paletteY + DRAWER_PAD,
                PALETTE_W - 2 * DRAWER_PAD, paletteH - 2 * DRAWER_PAD);

        int cl = innerLeft(), iw = innerWidth();
        List<PackChipRect> packChips = layoutPackChips(font, cl, iw, paletteY + DRAWER_PAD + GRID_TOP_PAD);
        for (PackChipRect chip : packChips) {
            boolean enabled = StickerCatalog.isPackEnabled(chip.pack());
            String label = trimToWidth(font, chip.pack(), chip.w() - 14);
            CalendarTheme.drawPackChip(g, font, chip.x(), chip.y(), chip.w(), chip.h(), label, vmx, vmy, enabled);
            if (interactive && vmx >= chip.x() && vmx < chip.x() + chip.w()
                    && vmy >= chip.y() && vmy < chip.y() + chip.h()) {
                hoverPackTooltip = chip.pack();
            }
            paletteHits.add(new CalendarLayout.HitRect(chip.x(), chip.y(), chip.w(), chip.h(), () -> {
                StickerCatalog.togglePack(chip.pack());
                selectedPaletteIndex = -1;
                relayout(layout);
            }));
        }

        var paper = CalendarTheme.paper();
        List<StickerCatalog.Entry> list = StickerCatalog.list();
        if (list.isEmpty()) {
            drawWrapped(g, font, Component.translatable("gui.abouttime.sticker.no_packs"),
                    cl, drGridTop + 8, iw, paper.guiTextDayDim, true);
        } else {
            int highlight = selectedPaletteIndex;
            if (selectedStickerId != null) {
                CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
                highlight = s != null ? CalendarStickerPalette.indexOf(s.textureId()) : -1;
            }
            palette.render(g, layout.uiScale, list, cl, iw, drGridTop, drGridBottom, highlight, vmx, vmy);
        }

        g.fill(cl, drDividerY, cl + iw, drDividerY + 1, paper.guiCellBorder);
        renderInspector(g, font, layout, cl, iw, vmx, vmy, partialTick);

        if (!interactive) { paletteHits.clear(); palette.clearHits(); }
    }

    private void renderInspector(GuiGraphics g, Font font, CalendarLayout layout,
                                 int cl, int iw, int vmx, int vmy, float partialTick) {
        var paper = CalendarTheme.paper();

        if (!hasInspectorContext()) {
            drawWrapped(g, font, Component.translatable("gui.abouttime.sticker.idle_hint"),
                    cl, drInspectorTop, iw, paper.guiTextDayDim, false);
            renderVisibilityRow(g, font, cl, iw, vmx, vmy,
                    Component.translatable("gui.abouttime.sticker.new_visibility"));
            return;
        }

        // Preview header for selected palette entry or placed sticker
        if (selectedStickerId != null) {
            CalendarSticker sel = CalendarStickerClientStore.byId(selectedStickerId);
            if (sel == null) {
                selectedStickerId = null;
                relayout(layout);
                return;
            }
            drawPreviewHeader(g, font, cl, iw, drInspectorTop, sel.textureId(),
                    StickerCatalog.displayNameFor(sel.textureId()));

            if (!CalendarStickerLayer.canEditLocal(sel)) {
                String cap = sel.caption().isBlank()
                        ? Component.translatable("gui.abouttime.sticker.no_caption").getString()
                        : sel.caption();
                drawWrapped(g, font, Component.literal(cap), cl, drCaptionBoxY, iw, paper.guiTextDay, false);
                g.drawString(font, trimToWidth(font,
                        Component.translatable("gui.abouttime.sticker.shared_by",
                                CalendarStickerLayer.ownerName(sel)).getString(), iw),
                        cl, drVisLabelY, paper.guiTextDayDim, false);
                return;
            }
        } else if (selectedPaletteIndex >= 0) {
            List<StickerCatalog.Entry> list = StickerCatalog.list();
            if (selectedPaletteIndex < list.size()) {
                StickerCatalog.Entry entry = list.get(selectedPaletteIndex);
                drawPreviewHeader(g, font, cl, iw, drInspectorTop, entry.textureId(), entry.displayName());
            }
        }

        // Theme-matched Caption box with crisp shadow-free ink rendering (no EditBox drop-shadow doubling!)
        boolean focused = captionBox != null && captionBox.isFocused();
        g.fill(cl, drCaptionBoxY, cl + iw, drCaptionBoxY + CAPTION_H, paper.guiCellFill);
        g.fill(cl + 1, drCaptionBoxY + 1, cl + iw - 1, drCaptionBoxY + 2, 0x22000000);
        CalendarTheme.drawRectBorder(g, cl, drCaptionBoxY, iw, CAPTION_H,
                focused ? paper.guiTodayBorder : paper.guiCellBorder);
        if (captionBox != null) {
            renderCleanCaptionText(g, font, cl + 4, CalendarTheme.centerTextY(drCaptionBoxY, CAPTION_H), iw - 8, focused);
        }

        renderVisibilityRow(g, font, cl, iw, vmx, vmy,
                Component.translatable("gui.abouttime.sticker.visibility"));

        if (selectedStickerId != null) {
            CalendarSticker sel = CalendarStickerClientStore.byId(selectedStickerId);
            if (sel != null && CalendarStickerLayer.canEditLocal(sel)) {
                CalendarTheme.drawDangerButton(g, font, cl, drDeleteY, iw, CTRL_H,
                        Component.translatable("gui.abouttime.sticker.delete").getString(), vmx, vmy);
                paletteHits.add(new CalendarLayout.HitRect(cl, drDeleteY, iw, CTRL_H, () -> deleteSelected(layout)));
            }
        }
    }

    private void renderCleanCaptionText(GuiGraphics g, Font font, int tx, int ty, int maxW, boolean focused) {
        if (captionBox == null) return;
        var paper = CalendarTheme.paper();
        String value = captionBox.getValue();
        if (value.isEmpty() && !focused) {
            String hint = trimToWidth(font, Component.translatable("gui.abouttime.sticker.caption_hint").getString(), maxW);
            g.drawString(font, hint, tx, ty, paper.guiTextDayDim, false);
            return;
        }
        int cursor = Math.max(0, Math.min(captionBox.getCursorPosition(), value.length()));
        // Keep the cursor visible within maxW when the caption is longer than the box
        String beforeCursor = value.substring(0, cursor);
        int start = 0;
        while (start < cursor && font.width(value.substring(start, cursor)) > maxW - 4) {
            start++;
        }
        String visible = font.plainSubstrByWidth(value.substring(start), maxW - 2);
        g.drawString(font, visible, tx, ty, paper.guiTextDay, false);

        if (focused && (Util.getMillis() / 450L) % 2L == 0L) {
            int cx = tx + font.width(beforeCursor.substring(start));
            if (cx <= tx + maxW) {
                g.fill(cx, ty - 1, cx + 1, ty + 8, paper.guiTextHeader);
            }
        }
    }

    private void drawPreviewHeader(GuiGraphics g, Font font, int x, int iw, int y, String textureId, String name) {
        var paper = CalendarTheme.paper();
        if (StickerCatalog.hasTexture(textureId)) {
            ResourceLocation rl = StickerCatalog.parse(textureId);
            if (rl != null) g.blit(rl, x, y + 1, 12, 12, 0f, 0f, 12, 12, 12, 12);
        }
        String trimmed = trimToWidth(font, name, iw - 16);
        g.drawString(font, trimmed, x + 16, y + 4, paper.guiTextHeader, false);
    }

    private void renderVisibilityRow(GuiGraphics g, Font font, int cl, int iw, int vmx, int vmy, Component label) {
        var paper = CalendarTheme.paper();
        String labelStr = trimToWidth(font, label.getString(), iw - 12);
        g.drawString(font, labelStr, cl, drVisLabelY, paper.guiTextDay, false);
        int qx = cl + iw - font.width("?");
        g.drawString(font, "?", qx, drVisLabelY, paper.guiTextDayDim, false);
        if (interactive && vmx >= cl && vmx < cl + iw && vmy >= drVisLabelY && vmy < drVisLabelY + LABEL_H + 2) {
            hoverVisibilityInfo = true;
        }
        boolean pub = effectiveVisibilityPublic();
        int half = iw / 2;
        CalendarTheme.drawVisibilitySegmented(g, font, cl, drVisToggleY, iw, CTRL_H,
                Component.translatable("gui.abouttime.sticker.private").getString(),
                Component.translatable("gui.abouttime.sticker.public").getString(),
                vmx, vmy, pub);
        paletteHits.add(new CalendarLayout.HitRect(cl, drVisToggleY, half, CTRL_H, () -> setVisibility(false)));
        paletteHits.add(new CalendarLayout.HitRect(cl + half, drVisToggleY, iw - half, CTRL_H, () -> setVisibility(true)));
    }

    void renderTab(GuiGraphics g, Font font, CalendarLayout layout, int baseRightEdge, int vmx, int vmy) {
        if (!StickerCatalog.hasAnyPack()) return;
        tabW = TAB_W;
        tabH = Math.min(TAB_H, layout.calBottom() - layout.calTop());
        int closedX = baseRightEdge + TAB_MARGIN;
        tabX = Math.round(closedX + ((paletteXOpen + PALETTE_W) - closedX) * ease);
        tabY = layout.calTop() + (layout.calBottom() - layout.calTop() - tabH) / 2;

        var paper = CalendarTheme.paper();
        boolean hover = vmx >= tabX && vmx < tabX + tabW && vmy >= tabY && vmy < tabY + tabH;
        g.fill(tabX + 1, tabY + 2, tabX + tabW + 1, tabY + tabH + 1, 0x50000000);
        g.fill(tabX, tabY, tabX + tabW, tabY + tabH, open ? paper.guiTodayFill : (hover ? paper.guiNavHover : paper.guiNavBg));
        CalendarTheme.drawRectBorder(g, tabX, tabY, tabW, tabH, open ? paper.guiTodayBorder : paper.guiNavBorder);
        g.fill(tabX + tabW - 1, tabY + 1, tabX + tabW, tabY + tabH - 1, 0x30FFFFFF);

        String s = Component.translatable("gui.abouttime.button.sticker").getString();
        g.pose().pushPose();
        g.pose().translate(tabX + tabW / 2f, tabY + tabH / 2f, 0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(90f));
        g.drawString(font, s, -font.width(s) / 2, -3, open ? paper.guiTextToday : paper.guiTextNav, false);
        g.pose().popPose();
    }

    void renderGridStickers(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, int vmx, int vmy) {
        layer.render(g, font, layout, snap, viewYear, viewMonth, selectedStickerId, open, vmx, vmy);
    }

    void renderGhostAndTooltips(GuiGraphics g, Font font, CalendarLayout layout, int mouseX, int mouseY) {
        if (open && selectedStickerId == null && !layer.isDragging() && selectedPaletteIndex >= 0) {
            List<StickerCatalog.Entry> list = StickerCatalog.list();
            double vmx = mouseX / layout.uiScale, vmy = mouseY / layout.uiScale;
            if (selectedPaletteIndex < list.size() && !isInPanel(vmx, vmy) && layout.isOverGrid(vmx, vmy)) {
                int size = Math.max(8, Math.round(CalendarTheme.STICKER_SIZE * layout.uiScale));
                g.setColor(1f, 1f, 1f, 0.75f);
                g.blit(list.get(selectedPaletteIndex).texture(), mouseX - size / 2, mouseY - size / 2,
                        size, size, 0f, 0f, size, size, size, size);
                g.setColor(1f, 1f, 1f, 1f);
            }
        }
        if (interactive && palette.hoverIndex >= 0 && palette.hoverIndex < StickerCatalog.list().size()) {
            g.renderTooltip(font, Component.literal(StickerCatalog.list().get(palette.hoverIndex).displayName()), mouseX, mouseY);
        }
        if (interactive && hoverPackTooltip != null) {
            boolean on = StickerCatalog.isPackEnabled(hoverPackTooltip);
            g.renderTooltip(font, Component.translatable(
                    on ? "gui.abouttime.sticker.pack_on" : "gui.abouttime.sticker.pack_off", hoverPackTooltip), mouseX, mouseY);
        }
        if (interactive && hoverVisibilityInfo) {
            g.renderTooltip(font, font.split(Component.translatable("gui.abouttime.sticker.visibility.tooltip"), 190), mouseX, mouseY);
        }
    }

    boolean isOverDrawer(double vmx, double vmy) {
        if (isInPanel(vmx, vmy)) return true;
        return tabW > 0 && vmx >= tabX && vmx < tabX + tabW && vmy >= tabY && vmy < tabY + tabH;
    }

    boolean handleScroll(double vmx, double vmy, double delta) {
        if (!interactive || !isInPanel(vmx, vmy)) return false;
        palette.scrollBy((int) (delta * 16.0));
        return true;
    }

    boolean handleClick(CalendarLayout layout, double vmx, double vmy, int button) {
        if (button == 1 && open) {
            if (selectedStickerId != null) { deselect(layout); return true; }
            if (selectedPaletteIndex >= 0) { selectedPaletteIndex = -1; relayout(layout); return true; }
            return false;
        }
        if (button != 0) return false;
        if (tabW > 0 && StickerCatalog.hasAnyPack()
                && vmx >= tabX && vmx < tabX + tabW && vmy >= tabY && vmy < tabY + tabH) {
            setOpen(!open, layout);
            return true;
        }
        for (CalendarLayout.HitRect h : paletteHits) {
            if (h.contains(vmx, vmy)) { h.action().run(); return true; }
        }
        if (interactive) {
            if (captionBox != null && captionBox.visible
                    && vmx >= innerLeft() && vmx < innerLeft() + innerWidth()
                    && vmy >= drCaptionBoxY && vmy < drCaptionBoxY + CAPTION_H) {
                captionBox.setFocused(true); captionBox.mouseClicked(vmx, vmy, button); return true;
            }
            if (captionBox != null) captionBox.setFocused(false);
            int hitIdx = palette.hitTest(vmx, vmy);
            if (hitIdx >= 0) { onThumbClick(hitIdx, layout); return true; }
            if (isInPanel(vmx, vmy)) return true;
        }
        return false;
    }

    boolean handleGridClick(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, double vx, double vy) {
        if (!open) return false;
        CalendarSticker hit = layer.topStickerAt(layout, snap, viewYear, viewMonth, vx, vy);
        if (hit != null) {
            select(hit, layout);
            if (CalendarStickerLayer.canEditLocal(hit)) layer.beginDrag(layout, snap, viewYear, viewMonth, hit, vx, vy);
            return true;
        }
        if (selectedStickerId != null) { deselect(layout); return true; }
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
        if (selectedStickerId == null || captionBox == null) return;
        CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
        if (s != null && CalendarStickerLayer.canEditLocal(s) && !captionBox.getValue().equals(s.caption())) {
            CalendarStickerLayer.sendAction(CalendarStickerActionC2SPayload.edit(
                    selectedStickerId, "", "", captionBox.getValue(), s.isPublic()));
        }
    }

    private void setOpen(boolean on, CalendarLayout layout) {
        open = on;
        if (on) {
            StickerCatalog.refresh();
        } else {
            commitCaptionEdit();
            selectedStickerId = null; selectedPaletteIndex = -1; layer.cancelDrag();
            if (captionBox != null) { captionBox.setFocused(false); captionBox.setValue(""); }
        }
        relayout(layout);
    }

    private void select(CalendarSticker s, CalendarLayout layout) {
        commitCaptionEdit();
        selectedStickerId = s.id();
        if (captionBox != null) captionBox.setValue(s.caption());
        selectedPaletteIndex = -1;
        relayout(layout);
    }

    private void deselect(CalendarLayout layout) {
        commitCaptionEdit();
        selectedStickerId = null; selectedPaletteIndex = -1;
        relayout(layout);
    }

    private void deleteSelected(CalendarLayout layout) {
        if (selectedStickerId == null) return;
        CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
        if (s != null && CalendarStickerLayer.canEditLocal(s)) {
            CalendarStickerLayer.sendAction(CalendarStickerActionC2SPayload.remove(selectedStickerId));
        }
        selectedStickerId = null;
        relayout(layout);
    }

    private void onThumbClick(int index, CalendarLayout layout) {
        List<StickerCatalog.Entry> list = StickerCatalog.list();
        if (index < 0 || index >= list.size()) return;
        if (selectedStickerId != null) {
            CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
            if (s != null && CalendarStickerLayer.canEditLocal(s)) {
                StickerCatalog.Entry e = list.get(index);
                CalendarStickerLayer.sendAction(CalendarStickerActionC2SPayload.edit(
                        selectedStickerId, e.textureId(), e.sourcePack(),
                        captionBox != null ? captionBox.getValue() : s.caption(), s.isPublic()));
            }
            return;
        }
        selectedPaletteIndex = (index == selectedPaletteIndex) ? -1 : index;
        relayout(layout);
    }

    private void placeAt(CalendarLayout layout, CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, double vx, double vy) {
        int day = layout.dayAtPoint(snap, viewYear, viewMonth, vx, vy);
        List<StickerCatalog.Entry> list = StickerCatalog.list();
        if (day < 0 || selectedPaletteIndex < 0 || selectedPaletteIndex >= list.size()) return;
        int[] cell = layout.cellRoot(snap, viewYear, viewMonth, day);
        if (cell == null) return;
        StickerCatalog.Entry e = list.get(selectedPaletteIndex);
        CalendarStickerLayer.sendAction(CalendarStickerActionC2SPayload.place(
                e.textureId(), e.sourcePack(), captionBox != null ? captionBox.getValue() : "",
                viewYear, viewMonth, day,
                (float) (vx - cell[0] - CalendarTheme.STICKER_SIZE / 2.0),
                (float) (vy - cell[1] - CalendarTheme.STICKER_SIZE / 2.0), newStickerPublic));
    }

    private boolean effectiveVisibilityPublic() {
        if (selectedStickerId != null) {
            CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
            if (s != null) return s.isPublic();
        }
        return newStickerPublic;
    }

    private void setVisibility(boolean pub) {
        if (selectedStickerId != null) {
            CalendarSticker s = CalendarStickerClientStore.byId(selectedStickerId);
            if (s != null && CalendarStickerLayer.canEditLocal(s) && s.isPublic() != pub) {
                CalendarStickerLayer.sendAction(CalendarStickerActionC2SPayload.edit(
                        selectedStickerId, "", "", captionBox != null ? captionBox.getValue() : s.caption(), pub));
            }
        } else {
            newStickerPublic = pub;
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

    private static int computePackBarHeight(@Nullable Font font, int iw) {
        List<String> packs = StickerCatalog.packNames();
        if (packs.isEmpty()) return 0;
        List<PackChipRect> chips = layoutPackChips(font, 0, iw, 0);
        int maxBottom = 0;
        for (PackChipRect c : chips) {
            maxBottom = Math.max(maxBottom, c.y() + c.h());
        }
        return maxBottom + 5;
    }

    private static List<PackChipRect> layoutPackChips(@Nullable Font font, int cl, int iw, int startY) {
        List<String> packs = StickerCatalog.packNames();
        if (packs.isEmpty()) return List.of();
        if (packs.size() == 1) {
            return List.of(new PackChipRect(cl, startY, iw, CTRL_H, packs.get(0)));
        }

        final int gap = 2;
        List<List<String>> rows = new ArrayList<>();
        List<List<Integer>> rowPrefs = new ArrayList<>();
        List<String> curRow = new ArrayList<>();
        List<Integer> curPrefs = new ArrayList<>();
        int curW = 0;

        for (String pack : packs) {
            int labelW = font != null ? font.width(pack) : pack.length() * 6;
            int prefW = Math.min(iw, Math.max(34, 5 + 3 + labelW + 6));
            if (!curRow.isEmpty() && curW + gap + prefW > iw) {
                rows.add(curRow);
                rowPrefs.add(curPrefs);
                curRow = new ArrayList<>();
                curPrefs = new ArrayList<>();
                curW = 0;
            }
            if (!curRow.isEmpty()) curW += gap;
            curRow.add(pack);
            curPrefs.add(prefW);
            curW += prefW;
        }
        if (!curRow.isEmpty()) {
            rows.add(curRow);
            rowPrefs.add(curPrefs);
        }

        int chipH = rows.size() > 1 ? PACK_MULTI_H : CTRL_H;
        List<PackChipRect> out = new ArrayList<>(packs.size());
        int y = startY;
        for (int r = 0; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            List<Integer> prefs = rowPrefs.get(r);
            int prefSum = 0;
            for (int w : prefs) prefSum += w;
            int avail = iw - gap * (row.size() - 1);
            int extra = Math.max(0, avail - prefSum);
            int x = cl;
            for (int i = 0; i < row.size(); i++) {
                int w;
                if (i == row.size() - 1) {
                    w = (cl + iw) - x;
                } else {
                    int bonus = extra / (row.size() - i);
                    extra -= bonus;
                    w = Math.min(prefs.get(i) + bonus, (cl + iw) - x);
                }
                out.add(new PackChipRect(x, y, Math.max(16, w), chipH, row.get(i)));
                x += w + gap;
            }
            y += chipH + gap;
        }
        return out;
    }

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
