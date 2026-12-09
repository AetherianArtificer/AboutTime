package com.aetherianartificer.abouttime.events;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

public final class CalendarMarkersClientStore {
    private static final AtomicLong REVISION = new AtomicLong();

    private record Index(
            List<CalendarMarker> all,
            Long2ObjectOpenHashMap<List<CalendarMarker>> byDay,
            Long2ObjectOpenHashMap<List<CalendarMarker>> byMonth
    ) {
        static final Index EMPTY = new Index(List.of(), emptyMap(), emptyMap());

        private static Long2ObjectOpenHashMap<List<CalendarMarker>> emptyMap() {
            Long2ObjectOpenHashMap<List<CalendarMarker>> m = new Long2ObjectOpenHashMap<>(0);
            m.defaultReturnValue(List.of());
            return m;
        }
    }

    private static volatile Index index = Index.EMPTY;

    private static final Comparator<CalendarMarker> PRIORITY_ORDER = Comparator
            .comparingInt((CalendarMarker m) -> categoryPriority(m.category()))
            .thenComparing(m -> m.titleFallback() != null && !m.titleFallback().isEmpty()
                    ? m.titleFallback()
                    : (m.titleKey() != null ? m.titleKey() : ""), String.CASE_INSENSITIVE_ORDER);

    private CalendarMarkersClientStore() {}

    public static long revision() {
        return REVISION.get();
    }

    public static void set(List<CalendarMarker> next) {
        if (next == null || next.isEmpty()) {
            index = Index.EMPTY;
            REVISION.incrementAndGet();
            return;
        }
        List<CalendarMarker> all = List.copyOf(next);
        Long2ObjectOpenHashMap<List<CalendarMarker>> dayMut = new Long2ObjectOpenHashMap<>(all.size() * 2);
        Long2ObjectOpenHashMap<List<CalendarMarker>> monthMut = new Long2ObjectOpenHashMap<>(24);
        for (CalendarMarker m : all) {
            long dk = dayKey(m.year(), m.monthIndex(), m.dayOfMonth());
            List<CalendarMarker> dl = dayMut.get(dk);
            if (dl == null) {
                dl = new ArrayList<>(2);
                dayMut.put(dk, dl);
            }
            dl.add(m);

            long mk = monthKey(m.year(), m.monthIndex());
            List<CalendarMarker> ml = monthMut.get(mk);
            if (ml == null) {
                ml = new ArrayList<>(8);
                monthMut.put(mk, ml);
            }
            ml.add(m);
        }

        Long2ObjectOpenHashMap<List<CalendarMarker>> byDay = new Long2ObjectOpenHashMap<>(dayMut.size() * 2);
        byDay.defaultReturnValue(List.of());
        for (Long2ObjectMap.Entry<List<CalendarMarker>> e : dayMut.long2ObjectEntrySet()) {
            List<CalendarMarker> list = e.getValue();
            if (list.size() > 1) list.sort(PRIORITY_ORDER);
            byDay.put(e.getLongKey(), List.copyOf(list));
        }

        Long2ObjectOpenHashMap<List<CalendarMarker>> byMonth = new Long2ObjectOpenHashMap<>(monthMut.size() * 2);
        byMonth.defaultReturnValue(List.of());
        for (Long2ObjectMap.Entry<List<CalendarMarker>> e : monthMut.long2ObjectEntrySet()) {
            byMonth.put(e.getLongKey(), List.copyOf(e.getValue()));
        }

        index = new Index(all, byDay, byMonth);
        REVISION.incrementAndGet();
    }

    public static List<CalendarMarker> all() {
        return index.all();
    }

    public static List<CalendarMarker> forDay(int year, int monthIndex, int dayOfMonth) {
        Long2ObjectOpenHashMap<List<CalendarMarker>> byDay = index.byDay();
        if (byDay.isEmpty()) return List.of();
        return byDay.get(dayKey(year, monthIndex, dayOfMonth));
    }

    public static List<CalendarMarker> forMonth(int year, int monthIndex) {
        Long2ObjectOpenHashMap<List<CalendarMarker>> byMonth = index.byMonth();
        if (byMonth.isEmpty()) return List.of();
        return byMonth.get(monthKey(year, monthIndex));
    }

    public static void clear() {
        index = Index.EMPTY;
        REVISION.incrementAndGet();
    }

    private static long dayKey(int year, int monthIndex, int dayOfMonth) {
        return (((long) year) << 16) | (((long) monthIndex & 0xFFL) << 8) | ((long) dayOfMonth & 0xFFL);
    }

    private static long monthKey(int year, int monthIndex) {
        return (((long) year) << 8) | ((long) monthIndex & 0xFFL);
    }

    private static int categoryPriority(String raw) {
        if (raw == null || raw.isBlank()) return 60;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "festival", "holiday" -> 10;
            case "lunar" -> 20;
            case "birthday" -> 30;
            case "anniversary" -> 32;
            case "founders_day" -> 35;
            case "chronicle" -> 40;
            case "season", "solar_term" -> 50;
            default -> 60;
        };
    }
}
