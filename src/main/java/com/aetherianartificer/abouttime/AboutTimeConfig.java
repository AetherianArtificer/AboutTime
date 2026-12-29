package com.aetherianartificer.abouttime;

//? if neoforge {
import net.neoforged.neoforge.common.ModConfigSpec;
//?} else if forge {
/*import net.minecraftforge.common.ForgeConfigSpec;
*///?}

public final class AboutTimeConfig {

    public enum HudMode { OFF, COMPACT, FULL }
    public enum HudPosition { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    //? if neoforge {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    public static final ModConfigSpec.ConfigValue<String> CALENDAR_PROFILE;
    public static final ModConfigSpec.BooleanValue CALENDAR_REAL_CLOCK;
    public static final ModConfigSpec.ConfigValue<String> CALENDAR_START_DATE_MODE;
    public static final ModConfigSpec.BooleanValue CALENDAR_RANDOMIZE_START;
    public static final ModConfigSpec.IntValue CALENDAR_START_YEAR;
    public static final ModConfigSpec.IntValue CALENDAR_START_MONTH;
    public static final ModConfigSpec.IntValue CALENDAR_START_DAY;
    public static final ModConfigSpec.IntValue CALENDAR_START_YEAR_MIN;
    public static final ModConfigSpec.IntValue CALENDAR_START_YEAR_MAX;
    public static final ModConfigSpec.ConfigValue<String> CALENDAR_START_SEASON;
    public static final ModConfigSpec.IntValue DAY_LENGTH_MINUTES;
    public static final ModConfigSpec.IntValue NIGHT_LENGTH_MINUTES;
    public static final ModConfigSpec.BooleanValue ENABLE_AGEABLE_CATCHUP;
    public static final ModConfigSpec.BooleanValue ENABLE_VILLAGER_BIRTHDAYS;
    public static final ModConfigSpec.BooleanValue ANNOUNCE_HOLIDAYS;
    public static final ModConfigSpec.ConfigValue<String> MOON_DISPLAY;
    public static final ModConfigSpec.IntValue KEEPER_AWAY_DAYS;

    public static final ModConfigSpec.EnumValue<HudMode> HUD_MODE;
    public static final ModConfigSpec.EnumValue<HudPosition> HUD_POSITION;
    public static final ModConfigSpec.BooleanValue HUD_24_HOUR_CLOCK;
    public static final ModConfigSpec.BooleanValue HUD_AUTO_YIELD;
    public static final ModConfigSpec.BooleanValue REDUCE_MOTION;
    public static final ModConfigSpec.BooleanValue FESTIVE_EASTER_EGG;
    public static final ModConfigSpec.ConfigValue<String> DISABLED_STICKER_PACKS;
    //?} else if forge {
    /*public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> CALENDAR_PROFILE;
    public static final ForgeConfigSpec.BooleanValue CALENDAR_REAL_CLOCK;
    public static final ForgeConfigSpec.ConfigValue<String> CALENDAR_START_DATE_MODE;
    public static final ForgeConfigSpec.BooleanValue CALENDAR_RANDOMIZE_START;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_YEAR;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_MONTH;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_DAY;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_YEAR_MIN;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_YEAR_MAX;
    public static final ForgeConfigSpec.ConfigValue<String> CALENDAR_START_SEASON;
    public static final ForgeConfigSpec.IntValue DAY_LENGTH_MINUTES;
    public static final ForgeConfigSpec.IntValue NIGHT_LENGTH_MINUTES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_AGEABLE_CATCHUP;
    public static final ForgeConfigSpec.BooleanValue ENABLE_VILLAGER_BIRTHDAYS;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_HOLIDAYS;
    public static final ForgeConfigSpec.ConfigValue<String> MOON_DISPLAY;
    public static final ForgeConfigSpec.IntValue KEEPER_AWAY_DAYS;

    public static final ForgeConfigSpec.EnumValue<HudMode> HUD_MODE;
    public static final ForgeConfigSpec.EnumValue<HudPosition> HUD_POSITION;
    public static final ForgeConfigSpec.BooleanValue HUD_24_HOUR_CLOCK;
    public static final ForgeConfigSpec.BooleanValue HUD_AUTO_YIELD;
    public static final ForgeConfigSpec.BooleanValue REDUCE_MOTION;
    public static final ForgeConfigSpec.BooleanValue FESTIVE_EASTER_EGG;
    public static final ForgeConfigSpec.ConfigValue<String> DISABLED_STICKER_PACKS;
    *///?}

    static {
        //? if neoforge {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        //?} else if forge {
        /*ForgeConfigSpec.Builder server = new ForgeConfigSpec.Builder();
        *///?}
        server.push("calendar");
        CALENDAR_PROFILE = server
                .comment("Active calendar profile id ('auto', 'abouttime:default', or any built-in/datapack profile id).")
                .define("profile", "auto");
        CALENDAR_REAL_CLOCK = server
                .comment("When true ('real_clock' mode), offline real-world days elapsed between saves advance the calendar and trigger catch-up hooks.")
                .define("realClockMode", false);
        CALENDAR_START_DATE_MODE = server
                .comment("How a brand-new world picks its starting date when no seasonal mod is installed: 'real_today' (default), 'random', or 'fixed'.")
                .define("startDateMode", "real_today");
        CALENDAR_RANDOMIZE_START = server
                .comment("Legacy fallback toggle; prefer startDateMode ('real_today', 'random', or 'fixed').")
                .define("randomizeStartDate", false);
        CALENDAR_START_YEAR = server
                .comment("Starting year when start date mode is fixed.")
                .defineInRange("startYear", 1000, -100000, 100000);
        CALENDAR_START_MONTH = server
                .comment("Starting month (1-based) when start date mode is fixed.")
                .defineInRange("startMonth", 1, 1, 24);
        CALENDAR_START_DAY = server
                .comment("Starting day of month (1-based) when start date mode is fixed.")
                .defineInRange("startDay", 1, 1, 60);
        CALENDAR_START_YEAR_MIN = server
                .comment("Minimum starting display year when start date mode is random.")
                .defineInRange("startYearMin", 1000, -100000, 100000);
        CALENDAR_START_YEAR_MAX = server
                .comment("Maximum starting display year when start date mode is random.")
                .defineInRange("startYearMax", 1400, -100000, 100000);
        CALENDAR_START_SEASON = server
                .comment("Optional starting season filter when randomizing the start date ('any', 'spring', 'summer', 'autumn', 'winter').")
                .define("startSeason", "any");
        DAY_LENGTH_MINUTES = server
                .comment("Daytime duration in real-world minutes (vanilla is 10; yields automatically to Hourglass, Time Control, and Better Days).")
                .defineInRange("dayLengthMinutes", 10, 2, 60);
        NIGHT_LENGTH_MINUTES = server
                .comment("Nighttime duration in real-world minutes (vanilla is 10; yields automatically to Hourglass, Time Control, and Better Days).")
                .defineInRange("nightLengthMinutes", 10, 2, 60);
        ENABLE_AGEABLE_CATCHUP = server
                .comment("Advance baby AgeableMob growth (animals, villagers) on offline real_clock catch-up.")
                .define("enableAgeableCatchup", true);
        ENABLE_VILLAGER_BIRTHDAYS = server
                .comment("Surface villager birthdays on the calendar when Townstead is installed.")
                .define("enableVillagerBirthdays", true);
        ANNOUNCE_HOLIDAYS = server
                .comment("Announce holidays and events marked with notify_on_rollover to online players at dawn.")
                .define("announceHolidays", true);
        MOON_DISPLAY = server
                .comment("Calendar moon display: 'phases_only' (default, no event spoilers), 'phases_and_forecasts' (also forecasts modded Blood/Harvest Moons), or 'off'.")
                .define("moonDisplay", "phases_only");
        server.pop();

        server.push("shifts");
        KEEPER_AWAY_DAYS = server
                .comment("Real days a Shift Board's keeper can be away before someone else may take it over, counted only while the server runs. 0 means never.")
                .defineInRange("keeperAwayDays", 14, 0, 365);
        server.pop();
        SERVER_SPEC = server.build();

        //? if neoforge {
        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        //?} else if forge {
        /*ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        *///?}
        client.push("hud");
        HUD_MODE = client
                .comment("Optional on-screen date and time HUD: OFF, COMPACT, or FULL.")
                .defineEnum("mode", HudMode.OFF);
        HUD_POSITION = client
                .comment("Screen corner for the About Time HUD.")
                .defineEnum("position", HudPosition.TOP_LEFT);
        HUD_24_HOUR_CLOCK = client
                .comment("Use 24-hour clock format on the HUD and Jade tooltips instead of 12-hour AM/PM.")
                .define("use24HourClock", false);
        HUD_AUTO_YIELD = client
                .comment("Automatically hide About Time's HUD when Stardew HUD or Timekeeper is installed.")
                .define("autoYieldToHudMods", true);
        client.pop();

        client.push("accessibility");
        REDUCE_MOTION = client
                .comment("Disable drawer slide and hover pulse animations in the calendar screen.")
                .define("reduceMotion", false);
        client.pop();

        client.push("seasonal");
        FESTIVE_EASTER_EGG = client
                .comment("Decorate calendars with subtle holly sprigs and snow trim on December 24-26 (matching Minecraft's Christmas chests).")
                .define("festiveEasterEgg", true);
        client.pop();

        client.push("stickers");
        DISABLED_STICKER_PACKS = client
                .comment("Comma-separated sticker pack names hidden from the calendar sticker palette.")
                .define("disabledPacks", "");
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private AboutTimeConfig() {}

    // The server values above are read through AboutTimeSettings (Switchboard), which falls back to them,
    // so a world's own choices take effect. Only the per-player client values are read here.

    public static HudMode getHudMode() {
        if (!CLIENT_SPEC.isLoaded()) return HudMode.OFF;
        try { return HUD_MODE.get(); } catch (Exception e) { return HudMode.OFF; }
    }

    public static HudPosition getHudPosition() {
        if (!CLIENT_SPEC.isLoaded()) return HudPosition.TOP_LEFT;
        try { return HUD_POSITION.get(); } catch (Exception e) { return HudPosition.TOP_LEFT; }
    }

    public static boolean isHud24HourClock() {
        if (!CLIENT_SPEC.isLoaded()) return false;
        try { return HUD_24_HOUR_CLOCK.get(); } catch (Exception e) { return false; }
    }

    public static boolean isHudAutoYield() {
        if (!CLIENT_SPEC.isLoaded()) return true;
        try { return HUD_AUTO_YIELD.get(); } catch (Exception e) { return true; }
    }

    public static boolean isReduceMotion() {
        if (!CLIENT_SPEC.isLoaded()) return false;
        try { return REDUCE_MOTION.get(); } catch (Exception e) { return false; }
    }

    public static boolean isFestiveEasterEgg() {
        if (!CLIENT_SPEC.isLoaded()) return true;
        try { return FESTIVE_EASTER_EGG.get(); } catch (Exception e) { return true; }
    }

    public static void setHudMode(HudMode mode) {
        try { HUD_MODE.set(mode); HUD_MODE.save(); } catch (Exception ignored) {}
    }

    public static java.util.Set<String> getDisabledStickerPacks() {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        try {
            String raw = DISABLED_STICKER_PACKS.get();
            if (raw != null && !raw.isBlank()) {
                for (String part : raw.split(",")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) out.add(trimmed);
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static void setDisabledStickerPacks(java.util.Collection<String> packs) {
        try {
            DISABLED_STICKER_PACKS.set(String.join(",", packs));
            DISABLED_STICKER_PACKS.save();
        } catch (Exception ignored) {}
    }
}
