package com.aetherianartificer.abouttime.api;

import com.aetherianartificer.abouttime.api.impl.v1.ProfileDetailsMapper;
import com.aetherianartificer.abouttime.api.v1.model.CalendarProfileDetails;
import com.aetherianartificer.abouttime.calendar.CalendarDateFormatter;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.Era;
import com.aetherianartificer.abouttime.calendar.LeapRule;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileDetailsMapperTest {

    @Test
    void keepsTranslatableNamesErasFormatsAndLeapRules() {
        Component month = Component.translatable("examplepack.month.one");
        CalendarProfile profile = new CalendarProfile(ResourceLocation.tryParse("examplepack:test"),
                Component.translatable("examplepack.name"), 1, List.of(new MonthDef(month, 30)), null,
                List.of(new WeekdayDef(Component.literal("Firstday"), Component.literal("Fir"))),
                List.of(new Era(Component.literal("Before"), 0, 9, Era.Direction.DESCENDING)),
                Map.of(CalendarDateFormatter.Style.SHORT, Component.literal("%s")),
                List.of(new LeapRule(
                        new LeapRule.AllOf(List.of(new LeapRule.Equals(4, 0), new LeapRule.In(10, new int[]{2, 13}))),
                        new LeapRule.InsertMonth(null, new MonthDef(Component.literal("Extra"), 5)))));

        CalendarProfileDetails details = ProfileDetailsMapper.map(profile);

        assertEquals("examplepack:test", details.id());
        assertEquals(month, details.months().get(0).name());
        assertEquals("Fir", details.weekdays().get(0).shortName().getString());
        assertEquals(Component.empty(), details.yearSuffix());
        assertTrue(details.eras().get(0).descending());
        assertTrue(details.formats().containsKey("short"));
        CalendarProfileDetails.LeapRule rule = details.leapRules().get(0);
        assertEquals(CalendarProfileDetails.MatchType.ALL, rule.when().type());
        assertEquals(List.of(2, 3), rule.when().parts().get(1).remainders());
        assertEquals(CalendarProfileDetails.ChangeType.INSERT_MONTH, rule.change().type());
        assertEquals(-1, rule.change().month());
        assertEquals(5, rule.change().days());
    }
}
