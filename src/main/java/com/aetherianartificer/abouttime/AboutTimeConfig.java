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
    public static final ModConfigSpec.BooleanValue CALENDAR_RANDOMIZE_START;
    public static final ModConfigSpec.IntValue CALENDAR_START_YEAR_MIN;
    public static final ModConfigSpec.IntValue CALENDAR_START_YEAR_MAX;
    public static final ModConfigSpec.BooleanValue ENABLE_AGEABLE_CATCHUP;
    public static final ModConfigSpec.BooleanValue ENABLE_VILLAGER_BIRTHDAYS;
    public static final ModConfigSpec.BooleanValue ANNOUNCE_HOLIDAYS;

    public static final ModConfigSpec.EnumValue<HudMode> HUD_MODE;
    public static final ModConfigSpec.EnumValue<HudPosition> HUD_POSITION;
    public static final ModConfigSpec.BooleanValue HUD_24_HOUR_CLOCK;
    public static final ModConfigSpec.BooleanValue HUD_AUTO_YIELD;
    public static final ModConfigSpec.BooleanValue REDUCE_MOTION;
    //?} else if forge {
    /*public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> CALENDAR_PROFILE;
    public static final ForgeConfigSpec.BooleanValue CALENDAR_REAL_CLOCK;
    public static final ForgeConfigSpec.BooleanValue CALENDAR_RANDOMIZE_START;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_YEAR_MIN;
    public static final ForgeConfigSpec.IntValue CALENDAR_START_YEAR_MAX;
    public static final ForgeConfigSpec.BooleanValue ENABLE_AGEABLE_CATCHUP;
    public static final ForgeConfigSpec.BooleanValue ENABLE_VILLAGER_BIRTHDAYS;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_HOLIDAYS;

    public static final ForgeConfigSpec.EnumValue<HudMode> HUD_MODE;
    public static final ForgeConfigSpec.EnumValue<HudPosition> HUD_POSITION;
    public static final ForgeConfigSpec.BooleanValue HUD_24_HOUR_CLOCK;
    public static final ForgeConfigSpec.BooleanValue HUD_AUTO_YIELD;
    public static final ForgeConfigSpec.BooleanValue REDUCE_MOTION;
    *///?}

    static {
        //? if neoforge {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        //?} else if forge {
        /*ForgeConfigSpec.Builder server = new ForgeConfigSpec.Builder();
        *///?}
        server.push("calendar");
        CALENDAR_PROFILE = server
                .comment("Active calendar profile id ('auto', 'abouttime:default', 'abouttime:serene', 'abouttime:tfc', 'abouttime:ecliptic', or any datapack profile id).")
                .define("profile", "auto");
        CALENDAR_REAL_CLOCK = server
                .comment("When true ('real_clock' mode), offline real-world days elapsed between saves advance the calendar and trigger catch-up hooks.")
                .define("realClockMode", false);
        CALENDAR_RANDOMIZE_START = server
                .comment("Randomize the starting date of a brand-new world when no seasonal mod is installed.")
                .define("randomizeStartDate", true);
        CALENDAR_START_YEAR_MIN = server
                .comment("Minimum starting display year when randomizeStartDate is enabled.")
                .defineInRange("startYearMin", 1000, -100000, 100000);
        CALENDAR_START_YEAR_MAX = server
                .comment("Maximum starting display year when randomizeStartDate is enabled.")
                .defineInRange("startYearMax", 1400, -100000, 100000);
        ENABLE_AGEABLE_CATCHUP = server
                .comment("Advance baby AgeableMob growth (animals, villagers) on offline real_clock catch-up.")
                .define("enableAgeableCatchup", true);
        ENABLE_VILLAGER_BIRTHDAYS = server
                .comment("Assign deterministic birthdays to vanilla/Villagers Reborn/Easy NPC villagers and surface them on the calendar.")
                .define("enableVillagerBirthdays", true);
        ANNOUNCE_HOLIDAYS = server
                .comment("Announce holidays and events marked with notify_on_rollover to online players at dawn.")
                .define("announceHolidays", true);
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
        CLIENT_SPEC = client.build();
    }

    private AboutTimeConfig() {}

    // The server values above are read through AboutTimeSettings (Switchboard), which falls back to them,
    // so a world's own choices take effect. Only the per-player client values are read here.

    public static HudMode getHudMode() {
        try { return HUD_MODE.get(); } catch (Exception e) { return HudMode.OFF; }
    }

    public static HudPosition getHudPosition() {
        try { return HUD_POSITION.get(); } catch (Exception e) { return HudPosition.TOP_LEFT; }
    }

    public static boolean isHud24HourClock() {
        try { return HUD_24_HOUR_CLOCK.get(); } catch (Exception e) { return false; }
    }

    public static boolean isHudAutoYield() {
        try { return HUD_AUTO_YIELD.get(); } catch (Exception e) { return true; }
    }

    public static boolean isReduceMotion() {
        try { return REDUCE_MOTION.get(); } catch (Exception e) { return false; }
    }
}
