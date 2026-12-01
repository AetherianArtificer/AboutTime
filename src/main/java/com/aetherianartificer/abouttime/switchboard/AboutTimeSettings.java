package com.aetherianartificer.abouttime.switchboard;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.switchboard.api.v1.SettingKey;
import com.aetherianartificer.switchboard.api.v1.SettingType;
import com.aetherianartificer.switchboard.api.v1.Switchboard;

import java.util.Set;

/**
 * About Time's world settings, as Switchboard settings over the server TOML. A value resolves as:
 * modpack lock, then the world's own choice (made in the setup wizard or with {@code /switchboard set}),
 * then the modpack default, then {@code abouttime-server.toml}. Client HUD and accessibility options are
 * per player and stay in the client TOML.
 *
 * <p>Read these through the accessors below, never the TOML values directly, so a world's choices take
 * effect.</p>
 */
public final class AboutTimeSettings {
    private AboutTimeSettings() {}

    public static final String AUTO = "auto";

    /** The choice that hands the profile to {@link #CUSTOM_PROFILE}, for datapack profiles. */
    public static final String CUSTOM = "custom";

    /** The built-in profiles the wizard offers, then {@link #CUSTOM}. */
    public static final String[] PROFILE_CHOICES = {
            AUTO, "abouttime:default", "abouttime:serene", "abouttime:tfc", "abouttime:ecliptic", CUSTOM};

    /**
     * The calendar profile. Its base value is the TOML's: a built-in profile reads as itself, anything else
     * (a datapack profile id) reads as {@link #CUSTOM}, with the id in {@link #CUSTOM_PROFILE}.
     */
    public static final SettingKey<String> PROFILE = SettingKey.backedBy("abouttime:calendar.profile",
            SettingType.choice(PROFILE_CHOICES), () -> isBuiltIn(tomlProfile()) ? tomlProfile() : CUSTOM);
    /** A datapack profile id, used when {@link #PROFILE} is {@link #CUSTOM}. Defaults to the TOML's id when that is not built in. */
    public static final SettingKey<String> CUSTOM_PROFILE = SettingKey.backedBy("abouttime:calendar.custom_profile",
            SettingType.text(256), () -> isBuiltIn(tomlProfile()) ? "" : tomlProfile());
    public static final SettingKey<Boolean> REAL_CLOCK = SettingKey.backedBy("abouttime:calendar.real_clock_mode",
            SettingType.bool(), AboutTimeConfig.CALENDAR_REAL_CLOCK::get);
    public static final SettingKey<Boolean> RANDOMIZE_START = SettingKey.backedBy("abouttime:calendar.randomize_start_date",
            SettingType.bool(), AboutTimeConfig.CALENDAR_RANDOMIZE_START::get);
    public static final SettingKey<Integer> START_YEAR_MIN = SettingKey.backedBy("abouttime:calendar.start_year_min",
            SettingType.integer(-100000, 100000), AboutTimeConfig.CALENDAR_START_YEAR_MIN::get);
    public static final SettingKey<Integer> START_YEAR_MAX = SettingKey.backedBy("abouttime:calendar.start_year_max",
            SettingType.integer(-100000, 100000), AboutTimeConfig.CALENDAR_START_YEAR_MAX::get);
    public static final SettingKey<Boolean> AGEABLE_CATCHUP = SettingKey.backedBy("abouttime:calendar.enable_ageable_catchup",
            SettingType.bool(), AboutTimeConfig.ENABLE_AGEABLE_CATCHUP::get);
    public static final SettingKey<Boolean> VILLAGER_BIRTHDAYS = SettingKey.backedBy("abouttime:calendar.enable_villager_birthdays",
            SettingType.bool(), AboutTimeConfig.ENABLE_VILLAGER_BIRTHDAYS::get);
    public static final SettingKey<Boolean> ANNOUNCE_HOLIDAYS = SettingKey.backedBy("abouttime:calendar.announce_holidays",
            SettingType.bool(), AboutTimeConfig.ANNOUNCE_HOLIDAYS::get);

    /** Shared with Townstead and Bit of a Mess: when off, About Time reports no season. */
    public static final SettingKey<Boolean> SEASONS = SettingKey.shared("seasons", SettingType.bool(), true);

    /** The start-date settings: changing one re-rolls a world still on its first day. */
    static final Set<String> START_DATE_IDS = Set.of(RANDOMIZE_START.id(), START_YEAR_MIN.id(), START_YEAR_MAX.id());
    /** Settings whose change alters what clients are shown (date, season, profile). */
    static final Set<String> CALENDAR_IDS = Set.of(PROFILE.id(), CUSTOM_PROFILE.id(), SEASONS.id(), REAL_CLOCK.id());

    /** The active calendar profile id: a built-in one, a datapack id, or {@code auto}. */
    public static String calendarProfile() {
        String chosen = Switchboard.get(PROFILE);
        if (chosen == null) chosen = AUTO;
        if (!CUSTOM.equals(chosen)) return chosen;
        String custom = Switchboard.get(CUSTOM_PROFILE);
        return custom == null || custom.isBlank() ? AUTO : custom.trim();
    }

    private static boolean isBuiltIn(String id) {
        for (String choice : PROFILE_CHOICES) if (!CUSTOM.equals(choice) && choice.equals(id)) return true;
        return false;
    }

    private static String tomlProfile() {
        String toml = AboutTimeConfig.CALENDAR_PROFILE.get();
        return toml == null || toml.isBlank() ? AUTO : toml.trim();
    }

    public static boolean realClockMode() {
        return bool(REAL_CLOCK, false);
    }

    /** {@code "real_clock"} or {@code "normal"}, the default before any per-world override. */
    public static String calendarTimeMode() {
        return realClockMode() ? "real_clock" : "normal";
    }

    public static boolean randomizeStart() {
        return bool(RANDOMIZE_START, true);
    }

    public static int startYearMin() {
        Integer value = Switchboard.get(START_YEAR_MIN);
        return value != null ? value : 1000;
    }

    public static int startYearMax() {
        Integer value = Switchboard.get(START_YEAR_MAX);
        return value != null ? value : 1400;
    }

    public static boolean ageableCatchup() {
        return bool(AGEABLE_CATCHUP, true);
    }

    public static boolean villagerBirthdays() {
        return bool(VILLAGER_BIRTHDAYS, true);
    }

    public static boolean announceHolidays() {
        return bool(ANNOUNCE_HOLIDAYS, true);
    }

    public static boolean seasons() {
        return bool(SEASONS, true);
    }

    private static boolean bool(SettingKey<Boolean> key, boolean otherwise) {
        Boolean value = Switchboard.get(key);
        return value != null ? value : otherwise;
    }
}
