package com.aetherianartificer.abouttime.events;

import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.calendar.SeasonClock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record CalendarEventDef(
        ResourceLocation id,
        Component title,
        Component description,
        String category,
        String icon,
        int color,
        @Nullable ResourceLocation profileFilter,
        boolean notifyOnRollover,
        RecurrenceRule rule
) {
    public sealed interface RecurrenceRule permits FixedDate, NthWeekday, Intercalary, SeasonDay {
        boolean matches(MinecraftServer server, CalendarProfile profile, int year, int monthIndex, int dayOfMonth, int dayOfWeek);
    }

    public record FixedDate(@Nullable Integer year, int month, int day) implements RecurrenceRule {
        @Override
        public boolean matches(MinecraftServer server, CalendarProfile profile, int y, int m, int d, int dow) {
            if (year != null && year != y) return false;
            return m == month && d == day;
        }
    }

    public record NthWeekday(int month, int weekday, int nth) implements RecurrenceRule {
        @Override
        public boolean matches(MinecraftServer server, CalendarProfile profile, int y, int m, int d, int dow) {
            if (m != month || dow != weekday || nth == 0) return false;
            int daysPerWeek = Math.max(1, profile.daysPerWeek());
            if (nth > 0) {
                int occurrence = ((d - 1) / daysPerWeek) + 1;
                return occurrence == nth;
            }
            int monthDays = profile.daysInMonth(y, m);
            int fromEnd = ((monthDays - d) / daysPerWeek) + 1;
            return fromEnd == -nth;
        }
    }

    public record Intercalary(@Nullable Integer month) implements RecurrenceRule {
        @Override
        public boolean matches(MinecraftServer server, CalendarProfile profile, int y, int m, int d, int dow) {
            if (month != null && month != m) return false;
            List<MonthDef> ms = profile.monthsForYear(y);
            if (m < 1 || m > ms.size()) return false;
            return ms.get(m - 1).days() == 1 && d == 1;
        }
    }

    public record SeasonDay(Season season, @Nullable String position, @Nullable Integer dayOfSeason) implements RecurrenceRule {
        @Override
        public boolean matches(MinecraftServer server, CalendarProfile profile, int y, int m, int d, int dow) {
            if (server == null) return false;
            var clockOpt = SeasonClock.current(server);
            if (clockOpt.isEmpty()) return false;
            int yearDays = clockOpt.get().yearDays();
            if (yearDays < 4) return false;
            int seasonDays = Math.max(1, yearDays / 4);
            int seasonStartDoy = switch (season) {
                case SPRING -> 1;
                case SUMMER -> seasonDays + 1;
                case AUTUMN -> seasonDays * 2 + 1;
                case WINTER -> seasonDays * 3 + 1;
            };
            int targetOffset;
            if (dayOfSeason != null && dayOfSeason >= 1) {
                targetOffset = Math.min(seasonDays, dayOfSeason) - 1;
            } else if ("mid".equalsIgnoreCase(position)) {
                targetOffset = seasonDays / 2;
            } else if ("end".equalsIgnoreCase(position)) {
                targetOffset = Math.max(0, seasonDays - 1);
            } else {
                targetOffset = 0;
            }
            int targetDoy = seasonStartDoy + targetOffset;
            int doy = profile.monthsForYear(y).subList(0, Math.max(0, Math.min(m - 1, profile.monthsForYear(y).size())))
                    .stream().mapToInt(MonthDef::days).sum() + d;
            return doy == targetDoy;
        }
    }
}
