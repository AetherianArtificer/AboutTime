package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.CalendarStickerActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStickerClientStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
//? if neoforge {
import net.neoforged.neoforge.network.PacketDistributor;
//?}
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

final class CalendarStickerLayer {
    @Nullable CalendarSticker hoverSticker = null;
    @Nullable private UUID draggingId = null;
    private double dragVX, dragVY, dragGrabDX, dragGrabDY;
    private boolean dragMoved = false;

    void resetFrame() { hoverSticker = null; }
    void cancelDrag() { draggingId = null; }
    boolean isDragging() { return draggingId != null; }

    void render(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                int viewYear, int viewMonth, @Nullable UUID selectedId, boolean showShareBadges, int vmx, int vmy) {
        List<CalendarSticker> all = CalendarStickerClientStore.get();
        if (all.isEmpty()) return;
        hoverSticker = layout.isOverGrid(vmx, vmy) ? topStickerAt(layout, snap, viewYear, viewMonth, vmx, vmy) : null;

        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.gridX(), layout.gridTop(), layout.gridRight(), layout.gridBottom());
        for (CalendarSticker s : all) {
            if (s.year() != viewYear || s.monthIndex() != viewMonth) continue;
            int[] o = stickerRoot(layout, snap, viewYear, viewMonth, s);
            if (o == null) continue;
            if (s == hoverSticker) drawGlow(g, o[0], o[1]);
            drawSticker(g, font, s, o[0], o[1]);
            if (showShareBadges && s.isPublic()) {
                int bx = o[0] + CalendarTheme.STICKER_SIZE - 4;
                int by = o[1] + CalendarTheme.STICKER_SIZE - 4;
                g.fill(bx - 1, by - 1, bx + 4, by + 4, 0xCC1E2B3A);
                g.fill(bx, by, bx + 3, by + 3, 0xFF56C2E8);
            }
            if (s.id().equals(selectedId)) {
                CalendarTheme.drawRectBorder(g, o[0] - 1, o[1] - 1,
                        CalendarTheme.STICKER_SIZE + 2, CalendarTheme.STICKER_SIZE + 2, CalendarTheme.SELECT_BORDER);
            }
        }
        //? if <1.21 {
        /*g.flush();
        *///?}
        g.disableScissor();
    }

    void beginDrag(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                   int viewYear, int viewMonth, CalendarSticker hit, double vx, double vy) {
        int[] o = stickerRoot(layout, snap, viewYear, viewMonth, hit);
        if (o == null) return;
        draggingId = hit.id();
        dragVX = vx;
        dragVY = vy;
        dragGrabDX = vx - o[0];
        dragGrabDY = vy - o[1];
        dragMoved = false;
    }

    boolean handleDrag(CalendarLayout layout, double mx, double my, int button, double dx, double dy) {
        if (button != 0 || draggingId == null) return false;
        dragVX = mx / layout.uiScale;
        dragVY = my / layout.uiScale;
        if (Math.abs(dx) > 0.01 || Math.abs(dy) > 0.01) dragMoved = true;
        return true;
    }

    boolean handleRelease(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                          int viewYear, int viewMonth, double mx, double my, int button) {
        if (button != 0 || draggingId == null) return false;
        UUID id = draggingId;
        draggingId = null;
        if (dragMoved && snap != null) {
            CalendarSticker s = CalendarStickerClientStore.byId(id);
            if (s != null && canEditLocal(s)) {
                int nx = (int) Math.round(mx / layout.uiScale - dragGrabDX);
                int ny = (int) Math.round(my / layout.uiScale - dragGrabDY);
                int day = layout.dayAtPoint(snap, viewYear, viewMonth,
                        nx + CalendarTheme.STICKER_SIZE / 2.0, ny + CalendarTheme.STICKER_SIZE / 2.0);
                int[] cell = day > 0 ? layout.cellRoot(snap, viewYear, viewMonth, day) : null;
                if (cell != null) {
                    sendAction(CalendarStickerActionC2SPayload.move(id, viewYear, viewMonth, day,
                            (float) (nx - cell[0]), (float) (ny - cell[1])));
                }
            }
        }
        return true;
    }

    @Nullable
    CalendarSticker topStickerAt(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                                 int viewYear, int viewMonth, double vx, double vy) {
        CalendarSticker found = null;
        for (CalendarSticker s : CalendarStickerClientStore.get()) {
            if (s.year() != viewYear || s.monthIndex() != viewMonth) continue;
            int[] o = stickerRoot(layout, snap, viewYear, viewMonth, s);
            if (o != null && vx >= o[0] && vx < o[0] + CalendarTheme.STICKER_SIZE
                    && vy >= o[1] && vy < o[1] + CalendarTheme.STICKER_SIZE) {
                found = s;
            }
        }
        return found;
    }

    @Nullable
    private int[] stickerRoot(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                              int viewYear, int viewMonth, CalendarSticker s) {
        if (s.id().equals(draggingId)) {
            return new int[]{(int) Math.round(dragVX - dragGrabDX), (int) Math.round(dragVY - dragGrabDY)};
        }
        int[] cell = layout.cellRoot(snap, viewYear, viewMonth, s.dayOfMonth());
        return cell == null ? null : new int[]{cell[0] + Math.round(s.offX()), cell[1] + Math.round(s.offY())};
    }

    private static void drawGlow(GuiGraphics g, int x, int y) {
        int s = CalendarTheme.STICKER_SIZE;
        g.fill(x - 3, y - 3, x + s + 3, y + s + 3, 0x18FFE680);
        g.fill(x - 2, y - 2, x + s + 2, y + s + 2, 0x28FFE680);
        g.fill(x - 1, y - 1, x + s + 1, y + s + 1, CalendarTheme.HOVER_GLOW);
    }

    private static void drawSticker(GuiGraphics g, Font font, CalendarSticker s, int x, int y) {
        int sz = CalendarTheme.STICKER_SIZE;
        if (StickerCatalog.hasTexture(s.textureId())) {
            ResourceLocation rl = StickerCatalog.parse(s.textureId());
            if (rl != null) g.blit(rl, x, y, sz, sz, 0f, 0f, sz, sz, sz, sz);
        } else {
            var paper = CalendarTheme.paper();
            g.fill(x, y, x + sz, y + sz, paper.guiCellFill);
            CalendarTheme.drawRectBorder(g, x, y, sz, sz, paper.guiCellBorder);
            CalendarTheme.drawRectBorder(g, x + 2, y + 2, sz - 4, sz - 4, paper.guiTodayBorder);
            CalendarTheme.drawCentered(g, font, StickerCatalog.shortLabel(s.textureId()),
                    x + sz / 2, CalendarTheme.centerTextY(y, sz), paper.guiTodayBorder);
        }
    }

    static boolean canEditLocal(CalendarSticker s) {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && (p.getUUID().equals(s.placedBy()) || p.hasPermissions(2));
    }

    static String ownerName(CalendarSticker s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(s.placedBy());
            if (info != null && info.getProfile() != null && info.getProfile().getName() != null) {
                return info.getProfile().getName();
            }
        }
        return "Another player";
    }

    static void sendAction(CalendarStickerActionC2SPayload payload) {
        //? if neoforge {
        PacketDistributor.sendToServer(payload);
        //?} else if forge {
        /*com.aetherianartificer.abouttime.AboutTimeNetwork.sendToServer(payload);
        *///?}
    }
}
