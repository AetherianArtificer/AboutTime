package com.aetherianartificer.abouttime.switchboard;

import com.aetherianartificer.abouttime.calendar.WorldCalendarTicker;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.compat.time.TimeControlBridge;
import com.aetherianartificer.switchboard.api.v1.Condition;
import com.aetherianartificer.switchboard.api.v1.Element;
import com.aetherianartificer.switchboard.api.v1.Page;
import com.aetherianartificer.switchboard.api.v1.PlayStyle;
import com.aetherianartificer.switchboard.api.v1.Ranks;
import com.aetherianartificer.switchboard.api.v1.Stage;
import com.aetherianartificer.switchboard.api.v1.Switchboard;
import com.aetherianartificer.switchboard.api.v1.Topics;

import java.util.Map;

import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.AGEABLE_CATCHUP;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.ANNOUNCE_HOLIDAYS;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.DAY_LENGTH_MINUTES;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.KEEPER_AWAY_DAYS;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.MOON_DISPLAY;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.MOON_OFF;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.MOON_PHASES_AND_FORECASTS;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.MOON_PHASES_ONLY;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.NIGHT_LENGTH_MINUTES;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.PROFILE;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.REAL_CLOCK;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.SEASONS;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_DATE_MODE;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_DAY;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_FIXED;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_MONTH;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_RANDOM;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_REAL_TODAY;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_SEASON;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_YEAR;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_YEAR_MAX;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_YEAR_MIN;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.VILLAGER_BIRTHDAYS;

public final class AboutTimeStage {
    private AboutTimeStage() {}

    public static final String ID = "abouttime";
    static final Condition SEASONS_MOD = Condition.modLoaded(CalendarCompat.TFC_MOD_ID)
            .or(Condition.modLoaded(CalendarCompat.SERENE_MOD_ID))
            .or(Condition.modLoaded(CalendarCompat.ECLIPTIC_MOD_ID));
    static final Condition NO_SEASONS_MOD = SEASONS_MOD.negate();
    static final Condition TIME_MOD = Condition.modLoaded(TimeControlBridge.HOURGLASS_MOD_ID)
            .or(Condition.modLoaded(TimeControlBridge.TIMECONTROL_MOD_ID))
            .or(Condition.modLoaded(TimeControlBridge.BETTERDAYS_MOD_ID));
    static final Condition NO_TIME_MOD = TIME_MOD.negate();
    static final Condition TOWNSTEAD = Condition.modLoaded("townstead");

    public static void register() {
        Switchboard.register(build());
        Switchboard.onChange(keys -> {
            for (String id : keys) {
                if (AboutTimeSettings.START_DATE_IDS.contains(id)) WorldCalendarTicker.onStartDateSettingsChanged();
                if (AboutTimeSettings.CALENDAR_IDS.contains(id)) WorldCalendarTicker.onCalendarSettingsChanged();
            }
        });
    }

    static Stage build() {
        Condition isFixed = NO_SEASONS_MOD.and(Condition.is(START_DATE_MODE, START_FIXED));
        Condition isRandom = NO_SEASONS_MOD.and(Condition.is(START_DATE_MODE, START_RANDOM));
        Condition isRealToday = NO_SEASONS_MOD.and(Condition.is(START_DATE_MODE, START_REAL_TODAY));

        return Stage.builder(ID)
                .rank(Ranks.TIME_AND_WORLD)
                .topic(Topics.TIME_AND_WORLD)
                .icon("abouttime:textures/gui/icon.png")
                .description("abouttime.switchboard.description")
                .tab(Page.of("main", "abouttime.switchboard.main",
                        Element.cycle(PROFILE),
                        Element.toggle(SEASONS),
                        Element.toggle(ANNOUNCE_HOLIDAYS),
                        Element.toggle(VILLAGER_BIRTHDAYS).when(TOWNSTEAD),
                        Element.field(KEEPER_AWAY_DAYS)))
                .tab(Page.of("time", "abouttime.switchboard.time",
                        Element.text("abouttime.switchboard.time.external_mod").when(TIME_MOD),
                        Element.slider(DAY_LENGTH_MINUTES).when(NO_TIME_MOD),
                        Element.slider(NIGHT_LENGTH_MINUTES).when(NO_TIME_MOD),
                        Element.cycle(MOON_DISPLAY),
                        Element.toggle(REAL_CLOCK),
                        Element.toggle(AGEABLE_CATCHUP).when(Condition.on(REAL_CLOCK))))
                .tab(Page.of("start_date", "abouttime.switchboard.start_date",
                        Element.text("abouttime.switchboard.start_date.seasons_mod").when(SEASONS_MOD),
                        Element.text("abouttime.switchboard.start_date.hint").when(NO_SEASONS_MOD),
                        Element.cycle(START_DATE_MODE).when(NO_SEASONS_MOD),
                        Element.field(START_YEAR).when(isFixed),
                        Element.field(START_MONTH).when(isFixed),
                        Element.field(START_DAY).when(isFixed),
                        Element.field(START_YEAR_MIN).when(isRandom),
                        Element.field(START_YEAR_MAX).when(isRandom),
                        Element.cycle(START_SEASON).when(isRandom),
                        Element.text("abouttime.switchboard.start_date.real_today_hint").when(isRealToday)))
                .style(PlayStyle.FULL, Map.of(
                        SEASONS, true, ANNOUNCE_HOLIDAYS, true,
                        VILLAGER_BIRTHDAYS, true, AGEABLE_CATCHUP, true, MOON_DISPLAY, MOON_PHASES_ONLY))
                .style(PlayStyle.COZY, Map.of(
                        SEASONS, true, ANNOUNCE_HOLIDAYS, true,
                        VILLAGER_BIRTHDAYS, true, DAY_LENGTH_MINUTES, 15, NIGHT_LENGTH_MINUTES, 8,
                        START_SEASON, "spring", MOON_DISPLAY, MOON_PHASES_AND_FORECASTS))
                .style(PlayStyle.HARD, Map.of(
                        SEASONS, true, DAY_LENGTH_MINUTES, 10, NIGHT_LENGTH_MINUTES, 15,
                        MOON_DISPLAY, MOON_PHASES_ONLY))
                .style(PlayStyle.LIGHT, Map.of(
                        ANNOUNCE_HOLIDAYS, false, VILLAGER_BIRTHDAYS, false,
                        DAY_LENGTH_MINUTES, 10, NIGHT_LENGTH_MINUTES, 10, MOON_DISPLAY, MOON_PHASES_ONLY))
                .style(PlayStyle.OFF, Map.of(
                        SEASONS, false, ANNOUNCE_HOLIDAYS, false,
                        VILLAGER_BIRTHDAYS, false, REAL_CLOCK, false, AGEABLE_CATCHUP, false,
                        DAY_LENGTH_MINUTES, 10, NIGHT_LENGTH_MINUTES, 10, MOON_DISPLAY, MOON_OFF))
                .build();
    }
}
