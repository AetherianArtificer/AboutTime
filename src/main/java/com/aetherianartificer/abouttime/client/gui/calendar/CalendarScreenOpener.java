package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.block.CalendarStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

// Isolates net.minecraft.client.* imports from CalendarBlock for dedicated-server safety.
public final class CalendarScreenOpener {
    private CalendarScreenOpener() {}

    public static void open() {
        open(CalendarStyle.DEFAULT);
    }

    public static void open(@Nullable ResourceLocation frameBlockId) {
        open(CalendarStyle.DEFAULT.withFrame(frameBlockId));
    }

    public static void open(@Nullable CalendarStyle style) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        CalendarStyle resolved = style != null ? style : CalendarStyle.DEFAULT;
        CalendarTheme.setActiveStyle(resolved);
        mc.setScreen(new CalendarScreen());
    }
}
