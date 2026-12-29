package com.aetherianartificer.abouttime.switchboard;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarProfileRegistry;
import com.aetherianartificer.abouttime.calendar.ComponentSync;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.switchboard.api.v1.Choices;
import com.aetherianartificer.switchboard.api.v1.SettingKey;
import com.aetherianartificer.switchboard.api.v1.SettingType;
import com.aetherianartificer.switchboard.api.v1.Switchboard;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * About Time's world settings, registered with Switchboard over the server TOML defaults.
 */
public final class AboutTimeSettings {
    private AboutTimeSettings() {}

    public static final String AUTO = "auto";
    public static final String START_RANDOM = "random";
    public static final String START_FIXED = "fixed";
    public static final String START_REAL_TODAY = "real_today";

    public static final String MOON_OFF = "off";
    public static final String MOON_PHASES_ONLY = "phases_only";
    public static final String MOON_PHASES_AND_FORECASTS = "phases_and_forecasts";

    public static final String[] START_DATE_MODES = { START_REAL_TODAY, START_RANDOM, START_FIXED };
    public static final String[] START_SEASONS = { "any", "spring", "summer", "autumn", "winter" };
    public static final String[] MOON_DISPLAY_MODES = { MOON_PHASES_ONLY, MOON_PHASES_AND_FORECASTS, MOON_OFF };

    public static final SettingKey<String> PROFILE = SettingKey.backedBy("abouttime:calendar.profile",
            SettingType.choice(AboutTimeSettings::calendarOptions), AboutTimeSettings::tomlProfile);
    public static final SettingKey<Boolean> REAL_CLOCK = SettingKey.backedBy("abouttime:calendar.real_clock_mode",
            SettingType.bool(), AboutTimeConfig.CALENDAR_REAL_CLOCK::get);
    public static final SettingKey<Integer> DAY_LENGTH_MINUTES = SettingKey.backedBy("abouttime:time.day_length_minutes",
            SettingType.integer(2, 60), AboutTimeConfig.DAY_LENGTH_MINUTES::get);
    public static final SettingKey<Integer> NIGHT_LENGTH_MINUTES = SettingKey.backedBy("abouttime:time.night_length_minutes",
            SettingType.integer(2, 60), AboutTimeConfig.NIGHT_LENGTH_MINUTES::get);

    public static final SettingKey<String> START_DATE_MODE = SettingKey.backedBy("abouttime:calendar.start_date_mode",
            SettingType.choice(START_DATE_MODES),
            () -> {
                String raw = AboutTimeConfig.CALENDAR_START_DATE_MODE.get();
                if (START_REAL_TODAY.equals(raw) || START_RANDOM.equals(raw) || START_FIXED.equals(raw)) {
                    return raw;
                }
                return AboutTimeConfig.CALENDAR_RANDOMIZE_START.get() ? START_RANDOM : START_REAL_TODAY;
            });
    public static final SettingKey<Integer> START_YEAR = SettingKey.backedBy("abouttime:calendar.start_year",
            SettingType.integer(-100000, 100000), AboutTimeConfig.CALENDAR_START_YEAR::get);
    public static final SettingKey<Integer> START_MONTH = SettingKey.backedBy("abouttime:calendar.start_month",
            SettingType.integer(1, 24), AboutTimeConfig.CALENDAR_START_MONTH::get);
    public static final SettingKey<Integer> START_DAY = SettingKey.backedBy("abouttime:calendar.start_day",
            SettingType.integer(1, 60), AboutTimeConfig.CALENDAR_START_DAY::get);
    public static final SettingKey<Integer> START_YEAR_MIN = SettingKey.backedBy("abouttime:calendar.start_year_min",
            SettingType.integer(-100000, 100000), AboutTimeConfig.CALENDAR_START_YEAR_MIN::get);
    public static final SettingKey<Integer> START_YEAR_MAX = SettingKey.backedBy("abouttime:calendar.start_year_max",
            SettingType.integer(-100000, 100000), AboutTimeConfig.CALENDAR_START_YEAR_MAX::get);
    public static final SettingKey<String> START_SEASON = SettingKey.backedBy("abouttime:calendar.start_season",
            SettingType.choice(START_SEASONS), AboutTimeConfig.CALENDAR_START_SEASON::get);

    public static final SettingKey<Boolean> AGEABLE_CATCHUP = SettingKey.backedBy("abouttime:calendar.enable_ageable_catchup",
            SettingType.bool(), AboutTimeConfig.ENABLE_AGEABLE_CATCHUP::get);
    public static final SettingKey<Boolean> VILLAGER_BIRTHDAYS = SettingKey.backedBy("abouttime:calendar.enable_villager_birthdays",
            SettingType.bool(), AboutTimeConfig.ENABLE_VILLAGER_BIRTHDAYS::get);
    public static final SettingKey<Boolean> ANNOUNCE_HOLIDAYS = SettingKey.backedBy("abouttime:calendar.announce_holidays",
            SettingType.bool(), AboutTimeConfig.ANNOUNCE_HOLIDAYS::get);
    public static final SettingKey<String> MOON_DISPLAY = SettingKey.backedBy("abouttime:time.moon_display",
            SettingType.choice(MOON_DISPLAY_MODES), AboutTimeConfig.MOON_DISPLAY::get);

    public static final SettingKey<Integer> KEEPER_AWAY_DAYS = SettingKey.backedBy("abouttime:shifts.keeper_away_days",
            SettingType.integer(0, 365), AboutTimeConfig.KEEPER_AWAY_DAYS::get);

    /** Shared with Townstead and Bit of a Mess: when off, About Time reports no season. */
    public static final SettingKey<Boolean> SEASONS = SettingKey.shared("seasons", SettingType.bool(), true);

    static final Set<String> START_DATE_IDS = Set.of(
            START_DATE_MODE.id(), START_YEAR.id(), START_MONTH.id(), START_DAY.id(),
            START_YEAR_MIN.id(), START_YEAR_MAX.id(), START_SEASON.id());
    static final Set<String> CALENDAR_IDS = Set.of(
            PROFILE.id(), SEASONS.id(), REAL_CLOCK.id(),
            VILLAGER_BIRTHDAYS.id(), MOON_DISPLAY.id());

    private static List<Choices.Option> calendarOptions() {
        List<Choices.Option> out = new ArrayList<>();
        out.add(Choices.Option.of(AUTO, "abouttime.switchboard.calendar.profile.auto", "Auto"));

        Collection<CalendarProfile> loaded = CalendarProfileRegistry.all();
        if (!loaded.isEmpty()) {
            for (CalendarProfile profile : loaded) {
                ResourceLocation id = profile.id();
                if (isUnloadedModProfile(id)) continue;
                String[] kf = ComponentSync.extract(profile.displayName());
                String key = kf[0].isEmpty() ? null : kf[0];
                String fallback = kf[1].isEmpty() ? id.toString() : kf[1];
                out.add(Choices.Option.of(id.toString(), key, fallback));
            }
            return out;
        }

        // Before datapacks load (e.g. title screen), surface the built-in profiles directly.
        out.add(Choices.Option.of("abouttime:default", "calendar_profile.abouttime.default.name", "Gregorian"));
        out.add(Choices.Option.of("abouttime:four_seasons", "calendar_profile.abouttime.four_seasons.name", "Four Seasons (112 Days)"));
        out.add(Choices.Option.of("abouttime:twelve_moons", "calendar_profile.abouttime.twelve_moons.name", "Twelve Moons (360 Days)"));
        out.add(Choices.Option.of("abouttime:thirteen_moons", "calendar_profile.abouttime.thirteen_moons.name", "Thirteen Moons (Fixed)"));
        out.add(Choices.Option.of("abouttime:folk", "calendar_profile.abouttime.folk.name", "Folk Seasonal"));
        out.add(Choices.Option.of("abouttime:bahai_badi", "calendar_profile.abouttime.bahai_badi.name", "Bahá'í Badí' Calendar"));
        out.add(Choices.Option.of("abouttime:buddhist", "calendar_profile.abouttime.buddhist.name", "Buddhist Calendar"));
        out.add(Choices.Option.of("abouttime:byzantine", "calendar_profile.abouttime.byzantine.name", "Byzantine Calendar"));
        out.add(Choices.Option.of("abouttime:chinese", "calendar_profile.abouttime.chinese.name", "Chinese Calendar"));
        out.add(Choices.Option.of("abouttime:coptic", "calendar_profile.abouttime.coptic.name", "Coptic Calendar"));
        out.add(Choices.Option.of("abouttime:egyptian_civil", "calendar_profile.abouttime.egyptian_civil.name", "Egyptian Civil Calendar"));
        out.add(Choices.Option.of("abouttime:ethiopian", "calendar_profile.abouttime.ethiopian.name", "Ethiopian Calendar"));
        out.add(Choices.Option.of("abouttime:hebrew", "calendar_profile.abouttime.hebrew.name", "Hebrew Calendar"));
        out.add(Choices.Option.of("abouttime:hindu_saka", "calendar_profile.abouttime.hindu_saka.name", "Hindu (Saka) Calendar"));
        out.add(Choices.Option.of("abouttime:islamic_hijri", "calendar_profile.abouttime.islamic_hijri.name", "Islamic (Hijri) Calendar"));
        out.add(Choices.Option.of("abouttime:japanese_imperial", "calendar_profile.abouttime.japanese_imperial.name", "Japanese Imperial Calendar"));
        out.add(Choices.Option.of("abouttime:julian", "calendar_profile.abouttime.julian.name", "Julian Calendar"));
        out.add(Choices.Option.of("abouttime:maya_haab", "calendar_profile.abouttime.maya_haab.name", "Maya Haab' Calendar"));
        out.add(Choices.Option.of("abouttime:nanakshahi", "calendar_profile.abouttime.nanakshahi.name", "Sikh (Nanakshahi) Calendar"));
        out.add(Choices.Option.of("abouttime:old_norse", "calendar_profile.abouttime.old_norse.name", "Old Norse Calendar"));
        out.add(Choices.Option.of("abouttime:persian_solar_hijri", "calendar_profile.abouttime.persian_solar_hijri.name", "Persian Solar Hijri Calendar"));
        out.add(Choices.Option.of("abouttime:roman_republican", "calendar_profile.abouttime.roman_republican.name", "Roman Republican Calendar"));
        out.add(Choices.Option.of("abouttime:sumerian_nippur", "calendar_profile.abouttime.sumerian_nippur.name", "Sumerian Nippur Calendar"));
        if (ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID)) {
            out.add(Choices.Option.of("abouttime:serene", "abouttime.switchboard.calendar.profile.abouttime:serene", "Serene Seasons"));
        }
        if (ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID)) {
            out.add(Choices.Option.of("abouttime:tfc", "abouttime.switchboard.calendar.profile.abouttime:tfc", "TerraFirmaCraft"));
        }
        if (ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID)) {
            out.add(Choices.Option.of("abouttime:ecliptic", "abouttime.switchboard.calendar.profile.abouttime:ecliptic", "Ecliptic Seasons"));
        }
        return out;
    }

    private static boolean isUnloadedModProfile(ResourceLocation id) {
        if (id == null || !"abouttime".equals(id.getNamespace())) return false;
        return switch (id.getPath()) {
            case "serene" -> !ModCompat.isLoaded(CalendarCompat.SERENE_MOD_ID);
            case "tfc" -> !ModCompat.isLoaded(CalendarCompat.TFC_MOD_ID);
            case "ecliptic" -> !ModCompat.isLoaded(CalendarCompat.ECLIPTIC_MOD_ID);
            default -> false;
        };
    }

    public static String calendarProfile() {
        String chosen = Switchboard.get(PROFILE);
        return chosen == null || chosen.isBlank() ? AUTO : chosen.trim();
    }

    private static String tomlProfile() {
        String toml = AboutTimeConfig.CALENDAR_PROFILE.get();
        return toml == null || toml.isBlank() ? AUTO : toml.trim();
    }

    public static boolean realClockMode() { return bool(REAL_CLOCK, false); }
    public static String calendarTimeMode() { return realClockMode() ? "real_clock" : "normal"; }
    public static int dayLengthMinutes() { return Math.max(2, Math.min(60, integer(DAY_LENGTH_MINUTES, 10))); }
    public static int nightLengthMinutes() { return Math.max(2, Math.min(60, integer(NIGHT_LENGTH_MINUTES, 10))); }

    public static String startDateMode() {
        String mode = Switchboard.get(START_DATE_MODE);
        return mode != null ? mode : START_RANDOM;
    }

    public static int startYear() { return integer(START_YEAR, 1000); }
    public static int startMonth() { return integer(START_MONTH, 1); }
    public static int startDay() { return integer(START_DAY, 1); }
    public static int startYearMin() { return integer(START_YEAR_MIN, 1000); }
    public static int startYearMax() { return integer(START_YEAR_MAX, 1400); }
    public static String startSeason() {
        String s = Switchboard.get(START_SEASON);
        return s != null ? s : "any";
    }

    public static boolean ageableCatchup() { return bool(AGEABLE_CATCHUP, true); }
    public static boolean villagerBirthdays() { return ModCompat.isLoaded("townstead") && bool(VILLAGER_BIRTHDAYS, true); }
    public static boolean announceHolidays() { return bool(ANNOUNCE_HOLIDAYS, true); }
    public static int keeperAwayDays() { return integer(KEEPER_AWAY_DAYS, 14); }
    public static boolean seasons() { return bool(SEASONS, true); }

    public static String moonDisplay() {
        String v = Switchboard.get(MOON_DISPLAY);
        return v != null ? v : MOON_PHASES_ONLY;
    }

    public static boolean showMoonPhases() {
        return !MOON_OFF.equals(moonDisplay());
    }

    public static boolean showLunarForecasts() {
        return MOON_PHASES_AND_FORECASTS.equals(moonDisplay());
    }

    private static boolean bool(SettingKey<Boolean> key, boolean otherwise) {
        Boolean value = Switchboard.get(key);
        return value != null ? value : otherwise;
    }

    private static int integer(SettingKey<Integer> key, int otherwise) {
        Integer value = Switchboard.get(key);
        return value != null ? value : otherwise;
    }
}
