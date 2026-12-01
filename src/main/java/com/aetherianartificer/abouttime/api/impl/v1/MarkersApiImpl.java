package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.v1.MarkersApi;
import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.model.CalendarMarkerView;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;

final class MarkersApiImpl implements MarkersApi {

    static CalendarMarkerView toView(CalendarMarker m) {
        return new CalendarMarkerView(m.id(), m.sourceId(), m.category(),
                m.titleComponent(), m.descriptionComponent(), m.icon(), m.color(),
                m.year(), m.monthIndex(), m.dayOfMonth(), m.notifyOnRollover());
    }

    @Override
    public List<CalendarMarkerView> forToday(MinecraftServer server) {
        try { return CalendarMarkers.forToday(server).stream().map(MarkersApiImpl::toView).toList(); }
        catch (Throwable t) { return List.of(); }
    }

    @Override
    public List<CalendarMarkerView> forDay(MinecraftServer server, int year, int monthIndex, int dayOfMonth) {
        try { return CalendarMarkers.forDay(server, year, monthIndex, dayOfMonth).stream().map(MarkersApiImpl::toView).toList(); }
        catch (Throwable t) { return List.of(); }
    }

    @Override
    public List<CalendarMarkerView> forMonth(MinecraftServer server, int year, int monthIndex) {
        try { return CalendarMarkers.forMonth(server, year, monthIndex).stream().map(MarkersApiImpl::toView).toList(); }
        catch (Throwable t) { return List.of(); }
    }

    @Override
    public Subscription registerProvider(String sourceId, MonthMarkerProvider provider) {
        if (sourceId == null || sourceId.isBlank() || provider == null) return () -> {};
        CalendarMarkers.registerProvider(sourceId, (server, year, month) -> {
            List<CalendarMarkerView> views = provider.markersForMonth(server, year, month);
            if (views == null || views.isEmpty()) return List.of();
            List<CalendarMarker> out = new ArrayList<>(views.size());
            for (CalendarMarkerView v : views) {
                out.add(CalendarMarker.fromComponents(v.id(), sourceId, v.category(),
                        v.title(), v.description(), v.icon(), v.color(),
                        v.year(), v.month(), v.dayOfMonth(), v.notifyOnRollover()));
            }
            return out;
        });
        return () -> CalendarMarkers.unregisterProvider(sourceId);
    }

    @Override
    public void broadcastRefresh(MinecraftServer server) {
        try { if (server != null) AboutTime.broadcastMarkersSync(server); }
        catch (Throwable ignored) {}
    }
}
