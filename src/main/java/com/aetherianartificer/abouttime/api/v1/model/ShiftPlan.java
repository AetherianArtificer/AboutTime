package com.aetherianartificer.abouttime.api.v1.model;

import java.util.List;

/**
 * Someone's day as 24 activities, starting at 6 AM: {@code ShiftsApi.IDLE}, {@code WORK}, {@code MEET} or {@code REST}.
 *
 * @param custom   false when they follow their usual day
 * @param weekly   true when {@code hours} is only today's part of a weekly plan, which can't be changed here
 * @param keptBy   id of the mod that stores the plan
 */
public record ShiftPlan(List<Integer> hours, boolean custom, boolean weekly, String keptBy) {
    public ShiftPlan {
        hours = List.copyOf(hours);
    }
}
