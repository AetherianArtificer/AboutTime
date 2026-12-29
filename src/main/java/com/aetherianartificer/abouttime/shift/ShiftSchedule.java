package com.aetherianartificer.abouttime.shift;

import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;

import java.util.Arrays;

final class ShiftSchedule extends Schedule {
    private static final Activity[] ACTIVITIES = { Activity.IDLE, Activity.WORK, Activity.MEET, Activity.REST };

    private final int[] hours;

    ShiftSchedule(int[] hours) {
        this.hours = hours.clone();
    }

    boolean follows(int[] day) {
        return Arrays.equals(hours, day);
    }

    @Override
    public Activity getActivityAt(int dayTime) {
        return ACTIVITIES[hours[Shifts.hourAt(dayTime)]];
    }
}
