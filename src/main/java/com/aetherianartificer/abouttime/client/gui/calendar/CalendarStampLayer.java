package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.CalendarStamp;
import com.aetherianartificer.abouttime.calendar.CalendarStampActionC2SPayload;
import com.aetherianartificer.abouttime.calendar.CalendarStampClientStore;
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

final class CalendarStampLayer {
    @Nullable CalendarStamp hoverStamp = null;
    @Nullable private UUID draggingId = null;
    private double dragVX, dragVY, dragGrabDX, dragGrabDY;
    private boolean dragMoved = false;

    void resetFrame() { hoverStamp = null; }
    void cancelDrag() { draggingId = null; }
    boolean isDragging() { return draggingId != null; }

    void render(GuiGraphics g, Font font, CalendarLayout layout, CalendarClientStore.Snapshot snap,
                int viewYear, int viewMonth, @Nullable UUID selectedId, int vmx, int vmy) {
        List<CalendarStamp> all = CalendarStampClientStore.get();
        if (all.isEmpty()) return;
        hoverStamp = layout.isOverGrid(vmx, vmy) ? topStampAt(layout, snap, viewYear, viewMonth, vmx, vmy) : null;

        CalendarTheme.enableVirtualScissor(g, layout.uiScale,
                layout.contentX, layout.gridTop(), layout.contentX + layout.contentW, layout.gridBottom());
        for (CalendarStamp s : all) {
            if (s.year() != viewYear || s.monthIndex() != viewMonth) continue;
            int[] o = stampRoot(layout, snap, viewYear, viewMonth, s);
            if (o == null) continue;
            if (s == hoverStamp) drawGlow(g, o[0], o[1]);
            drawStamp(g, font, s, o[0], o[1]);
            if (s.id().equals(selectedId)) {
                CalendarTheme.drawRectBorder(g, o[0] - 1, o[1] - 1,
                        CalendarTheme.STAMP_SIZE + 2, CalendarTheme.STAMP_SIZE + 2, CalendarTheme.SELECT_BORDER);
            }
        }
        g.disableScissor();
    }

    void beginDrag(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                   int viewYear, int viewMonth, CalendarStamp hit, double vx, double vy) {
        int[] o = stampRoot(layout, snap, viewYear, viewMonth, hit);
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
            CalendarStamp s = CalendarStampClientStore.byId(id);
            if (s != null && canEditLocal(s)) {
                int nx = (int) Math.round(mx / layout.uiScale - dragGrabDX);
                int ny = (int) Math.round(my / layout.uiScale - dragGrabDY);
                int day = layout.dayAtPoint(snap, viewYear, viewMonth,
                        nx + CalendarTheme.STAMP_SIZE / 2.0, ny + CalendarTheme.STAMP_SIZE / 2.0);
                int[] cell = day > 0 ? layout.cellRoot(snap, viewYear, viewMonth, day) : null;
                if (cell != null) {
                    sendAction(CalendarStampActionC2SPayload.move(id, viewYear, viewMonth, day,
                            (float) (nx - cell[0]), (float) (ny - cell[1])));
                }
            }
        }
        return true;
    }

    @Nullable
    CalendarStamp topStampAt(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                             int viewYear, int viewMonth, double vx, double vy) {
        CalendarStamp found = null;
        for (CalendarStamp s : CalendarStampClientStore.get()) {
            if (s.year() != viewYear || s.monthIndex() != viewMonth) continue;
            int[] o = stampRoot(layout, snap, viewYear, viewMonth, s);
            if (o != null && vx >= o[0] && vx < o[0] + CalendarTheme.STAMP_SIZE
                    && vy >= o[1] && vy < o[1] + CalendarTheme.STAMP_SIZE) {
                found = s;
            }
        }
        return found;
    }

    @Nullable
    private int[] stampRoot(CalendarLayout layout, CalendarClientStore.Snapshot snap,
                            int viewYear, int viewMonth, CalendarStamp s) {
        if (s.id().equals(draggingId)) {
            return new int[]{(int) Math.round(dragVX - dragGrabDX), (int) Math.round(dragVY - dragGrabDY)};
        }
        int[] cell = layout.cellRoot(snap, viewYear, viewMonth, s.dayOfMonth());
        return cell == null ? null : new int[]{cell[0] + Math.round(s.offX()), cell[1] + Math.round(s.offY())};
    }

    private static void drawGlow(GuiGraphics g, int x, int y) {
        int s = CalendarTheme.STAMP_SIZE;
        g.fill(x - 3, y - 3, x + s + 3, y + s + 3, 0x18FFE680);
        g.fill(x - 2, y - 2, x + s + 2, y + s + 2, 0x28FFE680);
        g.fill(x - 1, y - 1, x + s + 1, y + s + 1, CalendarTheme.HOVER_GLOW);
    }

    private static void drawStamp(GuiGraphics g, Font font, CalendarStamp s, int x, int y) {
        int sz = CalendarTheme.STAMP_SIZE;
        if (StampCatalog.hasTexture(s.textureId())) {
            ResourceLocation rl = StampCatalog.parse(s.textureId());
            if (rl != null) g.blit(rl, x, y, sz, sz, 0f, 0f, sz, sz, sz, sz);
        } else {
            g.fill(x, y, x + sz, y + sz, CalendarTheme.CELL_FILL);
            CalendarTheme.drawRectBorder(g, x, y, sz, sz, CalendarTheme.CELL_BORDER);
            CalendarTheme.drawRectBorder(g, x + 2, y + 2, sz - 4, sz - 4, CalendarTheme.TODAY_BORDER);
            CalendarTheme.drawCentered(g, font, StampCatalog.shortLabel(s.textureId()),
                    x + sz / 2, y + (sz - font.lineHeight) / 2, CalendarTheme.TODAY_BORDER);
        }
    }

    static boolean canEditLocal(CalendarStamp s) {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && (p.getUUID().equals(s.placedBy()) || p.hasPermissions(2));
    }

    static void sendAction(CalendarStampActionC2SPayload payload) {
        //? if neoforge {
        PacketDistributor.sendToServer(payload);
        //?} else if forge {
        /*com.aetherianartificer.abouttime.AboutTimeNetwork.sendToServer(payload);
        *///?}
    }
}
