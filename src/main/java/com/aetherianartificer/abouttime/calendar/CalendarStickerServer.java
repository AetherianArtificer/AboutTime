package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.UUID;

public final class CalendarStickerServer {
    private CalendarStickerServer() {}

    public static boolean apply(ServerPlayer sp, CalendarStickerActionC2SPayload p) {
        MinecraftServer server = sp.getServer();
        if (server == null) return false;
        CalendarStickerSavedData data = CalendarStickerSavedData.get(server);

        switch (p.action()) {
            case CalendarStickerActionC2SPayload.ACTION_PLACE: {
                String tex = p.textureId();
                if (tex == null || tex.isBlank()) return false;
                CalendarSticker s = new CalendarSticker(
                        UUID.randomUUID(), tex, nonNull(p.sourcePack()), sanitize(p.caption()),
                        p.year(), p.monthIndex(), p.dayOfMonth(), p.offX(), p.offY(), sp.getUUID(), p.isPublic());
                if (!data.add(s)) return false;
                AboutTimeAdvancements.onStickerPlaced(sp, s, data);
                return true;
            }
            case CalendarStickerActionC2SPayload.ACTION_MOVE: {
                CalendarSticker s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                data.replace(s.movedTo(p.year(), p.monthIndex(), p.dayOfMonth(), p.offX(), p.offY()));
                AboutTimeAdvancements.onStickerModified(sp);
                return true;
            }
            case CalendarStickerActionC2SPayload.ACTION_EDIT: {
                CalendarSticker s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                boolean texProvided = p.textureId() != null && !p.textureId().isBlank();
                String tex = texProvided ? p.textureId() : s.textureId();
                String src = texProvided ? nonNull(p.sourcePack()) : s.sourcePack();
                data.replace(s.withContent(tex, src, sanitize(p.caption()), p.isPublic()));
                AboutTimeAdvancements.onStickerModified(sp);
                return true;
            }
            case CalendarStickerActionC2SPayload.ACTION_REMOVE: {
                CalendarSticker s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                return data.remove(p.id());
            }
            default:
                return false;
        }
    }

    public static CalendarStickerSyncPayload snapshotFor(MinecraftServer server, ServerPlayer viewer) {
        UUID id = viewer.getUUID();
        ArrayList<CalendarSticker> visible = new ArrayList<>();
        for (CalendarSticker s : CalendarStickerSavedData.get(server).all()) {
            if (s.isPublic() || s.placedBy().equals(id)) visible.add(s);
        }
        return new CalendarStickerSyncPayload(visible);
    }

    private static boolean canEdit(ServerPlayer sp, CalendarSticker s) {
        return sp.getUUID().equals(s.placedBy()) || sp.hasPermissions(2);
    }

    private static String nonNull(String s) { return s == null ? "" : s; }

    private static String sanitize(String caption) {
        if (caption == null) return "";
        return caption.length() > CalendarStickerSavedData.MAX_CAPTION_LEN
                ? caption.substring(0, CalendarStickerSavedData.MAX_CAPTION_LEN) : caption;
    }
}
