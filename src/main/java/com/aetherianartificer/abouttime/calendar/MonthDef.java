package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;

public record MonthDef(Component commonName, int days) {
    public MonthDef {
        if (days <= 0) throw new IllegalArgumentException("MonthDef days must be > 0");
    }
}
