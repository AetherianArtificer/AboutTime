package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.api.v1.ShiftsApi;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** A day is 24 activities, one per hour from 6 AM. */
public final class Shifts {
    public static final int HOURS = 24;
    public static final int TICKS_PER_HOUR = 1000;

    public enum Preset {
        USUAL("001111111220333333333333"),
        EARLY("111111122033333333333300"),
        LATE("333300111111122033333333"),
        NIGHT("333333330220111111111033"),
        DAY_OFF("000220000220333333333333");

        private final int[] hours;

        Preset(String hours) {
            this.hours = hours.chars().map(c -> c - '0').toArray();
        }

        public int[] hours() {
            return hours.clone();
        }

        public String key() {
            return "gui.abouttime.shifts.preset." + name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Preset of(int[] hours) {
            for (Preset preset : values()) {
                if (Arrays.equals(preset.hours, hours)) return preset;
            }
            return null;
        }
    }

    private Shifts() {}

    public static int hourAt(long dayTime) {
        return (int) (Math.floorMod(dayTime, 24000L) / TICKS_PER_HOUR);
    }

    public static boolean valid(int[] hours) {
        return hours != null && hours.length == HOURS
                && Arrays.stream(hours).allMatch(id -> id >= ShiftsApi.IDLE && id <= ShiftsApi.REST);
    }

    public static List<Integer> toList(int[] hours) {
        return Arrays.stream(hours).boxed().toList();
    }

    @Nullable
    public static int[] fromList(@Nullable List<Integer> hours) {
        if (hours == null || hours.stream().anyMatch(Objects::isNull)) return null;
        int[] day = hours.stream().mapToInt(Integer::intValue).toArray();
        return valid(day) ? day : null;
    }
}
