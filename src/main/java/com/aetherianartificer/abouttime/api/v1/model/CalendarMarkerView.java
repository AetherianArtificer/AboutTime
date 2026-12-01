package com.aetherianartificer.abouttime.api.v1.model;

import net.minecraft.network.chat.Component;

public record CalendarMarkerView(
        String id,
        String sourceId,
        String category,
        Component title,
        Component description,
        String icon,
        int color,
        int year,
        int month,
        int dayOfMonth,
        boolean notifyOnRollover
) {}
