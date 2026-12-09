package com.aetherianartificer.abouttime.time;

import net.minecraft.network.chat.Component;

public record LunarEvent(
        String id,
        Component title,
        Component description,
        int color,
        boolean special,
        int redstonePower
) {}
