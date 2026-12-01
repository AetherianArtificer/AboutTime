package com.aetherianartificer.abouttime.compat.calendar.bridge;

import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.DynamicProfileSource;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public final class TfcProfileSource implements DynamicProfileSource {

    private static final String NAME_KEY = "calendar_profile.abouttime.tfc.name";
    private static final String[] MONTHS = {
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december"
    };
    private static final String[] DAYS = {
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
    };
    private static final String[] DAYS_SHORT = {
            "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    };

    @Override
    public Optional<CalendarProfile> tryBuild(ResourceLocation id) {
        ResourceLocation canon = CalendarCompat.canonicalize(id);
        if (!CalendarCompat.tfcId().equals(canon)) return Optional.empty();
        if (!ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)) return Optional.empty();
        OptionalInt daysInMonth = TfcBridge.daysInMonth();
        if (daysInMonth.isEmpty()) return Optional.empty();
        int days = daysInMonth.getAsInt();

        List<MonthDef> months = new ArrayList<>(MONTHS.length);
        for (String month : MONTHS) {
            months.add(new MonthDef(Component.translatableWithFallback("tfc.enum.month." + month, english(month)), days));
        }
        List<WeekdayDef> weekdays = new ArrayList<>(DAYS.length);
        for (int i = 0; i < DAYS.length; i++) {
            String day = DAYS[i];
            weekdays.add(new WeekdayDef(
                    Component.translatableWithFallback("tfc.enum.day." + day, english(day)),
                    Component.translatableWithFallback("calendar_profile.abouttime.default.weekday." + day + ".short", DAYS_SHORT[i])));
        }
        return Optional.of(new CalendarProfile(canon,
                Component.translatableWithFallback(NAME_KEY, "TerraFirmaCraft"), DAYS.length, months, null, weekdays));
    }

    @Override
    public Set<ResourceLocation> knownIds() {
        return ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)
                ? Set.of(CalendarCompat.tfcId())
                : Set.of();
    }

    private static String english(String key) {
        return Character.toUpperCase(key.charAt(0)) + key.substring(1);
    }
}
