package com.aetherianartificer.abouttime.calendar;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalendarStretchTest {

    @Test
    void proportionalLengthsSumToTargetYear() {
        int[] gregorian = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        int[] stretched = CalendarStretch.lengths(gregorian, 96);
        assertEquals(12, stretched.length);
        assertEquals(96, Arrays.stream(stretched).sum());
    }

    @Test
    void everyMonthKeepsAtLeastOneDay() {
        int[] weights = {100, 100, 1, 1};
        int[] stretched = CalendarStretch.lengths(weights, 8);
        assertEquals(8, Arrays.stream(stretched).sum());
        for (int len : stretched) {
            assertEquals(true, len >= 1);
        }
    }

    @Test
    void alignShiftPlacesTodayOnProviderDay() {
        long shift = CalendarStretch.alignShift(10L, 0.25, 100);
        assertEquals(15L, shift);
        assertEquals(25L, Math.floorMod(10L + shift, 100L));
    }
}
