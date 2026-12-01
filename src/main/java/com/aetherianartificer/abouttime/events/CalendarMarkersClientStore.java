package com.aetherianartificer.abouttime.events;

import java.util.ArrayList;
import java.util.List;

public final class CalendarMarkersClientStore {
    private static volatile List<CalendarMarker> markers = List.of();

    private CalendarMarkersClientStore() {}

    public static void set(List<CalendarMarker> next) {
        markers = next == null ? List.of() : List.copyOf(next);
    }

    public static List<CalendarMarker> all() { return markers; }

    public static List<CalendarMarker> forDay(int year, int monthIndex, int dayOfMonth) {
        List<CalendarMarker> snapshot = markers;
        if (snapshot.isEmpty()) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        for (CalendarMarker m : snapshot) {
            if (m.year() == year && m.monthIndex() == monthIndex && m.dayOfMonth() == dayOfMonth) {
                out.add(m);
            }
        }
        return out;
    }

    public static List<CalendarMarker> forMonth(int year, int monthIndex) {
        List<CalendarMarker> snapshot = markers;
        if (snapshot.isEmpty()) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        for (CalendarMarker m : snapshot) {
            if (m.year() == year && m.monthIndex() == monthIndex) {
                out.add(m);
            }
        }
        return out;
    }

    public static void clear() { markers = List.of(); }
}
