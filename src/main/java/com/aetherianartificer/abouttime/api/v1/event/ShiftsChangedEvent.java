package com.aetherianartificer.abouttime.api.v1.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.UUID;

/** {@code hours} is empty when they went back to their usual day. {@code source} is whoever made the change. */
public record ShiftsChangedEvent(
        MinecraftServer server,
        UUID who,
        List<Integer> hours,
        ResourceLocation source
) implements AboutTimeEvent {}
