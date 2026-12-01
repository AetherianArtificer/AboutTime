package com.aetherianartificer.abouttime.switchboard;

import com.aetherianartificer.abouttime.calendar.WorldCalendarTicker;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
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
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.CUSTOM_PROFILE;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.PROFILE;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.RANDOMIZE_START;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.REAL_CLOCK;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.SEASONS;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_YEAR_MAX;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.START_YEAR_MIN;
import static com.aetherianartificer.abouttime.switchboard.AboutTimeSettings.VILLAGER_BIRTHDAYS;

/**
 * About Time's step in the Switchboard setup wizard. Time and calendar come first ({@link Ranks#TIME_AND_WORLD}):
 * the other stages (Townstead, Bit of a Mess…) build on the calendar and on {@code shared:seasons}, which
 * About Time, as the first stage, owns.
 */
public final class AboutTimeStage {
    private AboutTimeStage() {}

    public static final String ID = "abouttime";
    static final String START_DATE_PAGE = "start_date";
    /** A seasons mod About Time follows is installed (see {@link CalendarCompat#isSeasonalModLoaded()}). */
    static final Condition SEASONS_MOD = Condition.modLoaded(CalendarCompat.TFC_MOD_ID)
            .or(Condition.modLoaded(CalendarCompat.SERENE_MOD_ID))
            .or(Condition.modLoaded(CalendarCompat.ECLIPTIC_MOD_ID));

    /** Call during mod construction. */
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
        return Stage.builder(ID)
                .rank(Ranks.TIME_AND_WORLD)
                .topic(Topics.TIME_AND_WORLD)
                // The mod logo, padded square and shrunk to 32x32 (Switchboard draws it at 12-16px).
                .icon("abouttime:textures/gui/icon.png")
                .description("abouttime.switchboard.description")
                .tab(Page.of("main", "abouttime.switchboard.main",
                        Element.cycle(PROFILE),
                        Element.field(CUSTOM_PROFILE).when(Condition.is(PROFILE, AboutTimeSettings.CUSTOM)),
                        Element.toggle(SEASONS),
                        Element.toggle(REAL_CLOCK),
                        Element.toggle(AGEABLE_CATCHUP).when(Condition.on(REAL_CLOCK)),
                        Element.toggle(VILLAGER_BIRTHDAYS),
                        Element.toggle(ANNOUNCE_HOLIDAYS),
                        // A seasons mod owns the date, so About Time picks no start date of its own.
                        Element.link(START_DATE_PAGE, "abouttime.switchboard.start_date_link").when(SEASONS_MOD.negate()),
                        Element.text("abouttime.switchboard.start_date.seasons_mod").when(SEASONS_MOD)))
                .page(Page.of(START_DATE_PAGE, "abouttime.switchboard.start_date",
                        Element.text("abouttime.switchboard.start_date.hint"),
                        Element.toggle(RANDOMIZE_START),
                        Element.slider(START_YEAR_MIN).when(Condition.on(RANDOMIZE_START)),
                        Element.slider(START_YEAR_MAX).when(Condition.on(RANDOMIZE_START))))
                .style(PlayStyle.FULL, Map.of(SEASONS, true, VILLAGER_BIRTHDAYS, true, ANNOUNCE_HOLIDAYS, true, AGEABLE_CATCHUP, true))
                .style(PlayStyle.COZY, Map.of(SEASONS, true, VILLAGER_BIRTHDAYS, true, ANNOUNCE_HOLIDAYS, true))
                .style(PlayStyle.HARD, Map.of(SEASONS, true))
                .style(PlayStyle.LIGHT, Map.of(VILLAGER_BIRTHDAYS, false, ANNOUNCE_HOLIDAYS, false))
                .style(PlayStyle.OFF, Map.of(SEASONS, false, VILLAGER_BIRTHDAYS, false, ANNOUNCE_HOLIDAYS, false,
                        REAL_CLOCK, false, AGEABLE_CATCHUP, false))
                .build();
    }
}
