package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.UUID;

public final class CalendarStampServer {
    private CalendarStampServer() {}

    public static boolean apply(ServerPlayer sp, CalendarStampActionC2SPayload p) {
        MinecraftServer server = sp.getServer();
        if (server == null) return false;
        CalendarStampSavedData data = CalendarStampSavedData.get(server);

        switch (p.action()) {
            case CalendarStampActionC2SPayload.ACTION_PLACE: {
                String tex = p.textureId();
                if (tex == null || tex.isBlank()) return false;
                CalendarStamp s = new CalendarStamp(
                        UUID.randomUUID(), tex, nonNull(p.sourcePack()), sanitize(p.caption()),
                        p.year(), p.monthIndex(), p.dayOfMonth(), p.offX(), p.offY(), sp.getUUID(), p.isPublic());
                if (!data.add(s)) return false;
                AboutTimeAdvancements.onStampPlaced(sp, s, data);
                return true;
            }
            case CalendarStampActionC2SPayload.ACTION_MOVE: {
                CalendarStamp s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                data.replace(s.movedTo(p.year(), p.monthIndex(), p.dayOfMonth(), p.offX(), p.offY()));
                AboutTimeAdvancements.onStampModified(sp);
                return true;
            }
            case CalendarStampActionC2SPayload.ACTION_EDIT: {
                CalendarStamp s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                boolean texProvided = p.textureId() != null && !p.textureId().isBlank();
                String tex = texProvided ? p.textureId() : s.textureId();
                String src = texProvided ? nonNull(p.sourcePack()) : s.sourcePack();
                data.replace(s.withContent(tex, src, sanitize(p.caption()), p.isPublic()));
                AboutTimeAdvancements.onStampModified(sp);
                return true;
            }
            case CalendarStampActionC2SPayload.ACTION_REMOVE: {
                CalendarStamp s = data.get(p.id());
                if (s == null || !canEdit(sp, s)) return false;
                return data.remove(p.id());
            }
            default:
                return false;
        }
    }

    public static CalendarStampSyncPayload snapshotFor(MinecraftServer server, ServerPlayer viewer) {
        UUID id = viewer.getUUID();
        ArrayList<CalendarStamp> visible = new ArrayList<>();
        for (CalendarStamp s : CalendarStampSavedData.get(server).all()) {
            if (s.isPublic() || s.placedBy().equals(id)) visible.add(s);
        }
        return new CalendarStampSyncPayload(visible);
    }

    private static boolean canEdit(ServerPlayer sp, CalendarStamp s) {
        return sp.getUUID().equals(s.placedBy()) || sp.hasPermissions(2);
    }

    private static String nonNull(String s) { return s == null ? "" : s; }

    private static String sanitize(String caption) {
        if (caption == null) return "";
        return caption.length() > CalendarStampSavedData.MAX_CAPTION_LEN
                ? caption.substring(0, CalendarStampSavedData.MAX_CAPTION_LEN) : caption;
    }
}
