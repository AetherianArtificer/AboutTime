package com.aetherianartificer.abouttime.client.gui.calendar;

import net.minecraft.client.Minecraft;

// Isolates net.minecraft.client.* imports from CalendarBlock for dedicated-server safety.
public final class CalendarScreenOpener {
    private CalendarScreenOpener() {}

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.setScreen(new CalendarScreen());
    }
}
