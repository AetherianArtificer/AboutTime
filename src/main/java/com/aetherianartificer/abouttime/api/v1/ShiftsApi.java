package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.ShiftPlan;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Daily shifts for villagers, or for anyone else a mod wants to keep hours for. Only villagers follow theirs by themselves. */
public interface ShiftsApi {

    int IDLE = 0;
    int WORK = 1;
    int MEET = 2;
    int REST = 3;

    @FunctionalInterface
    interface ShiftGuard {
        boolean mayChange(ServerPlayer player, Entity villager);
    }

    ShiftPlan plan(Entity entity);

    /** The hours About Time itself stores for someone, who doesn't have to be loaded. */
    Optional<List<Integer>> stored(MinecraftServer server, UUID who);

    /** Takes exactly 24 activities. False if they are invalid, or a weekly plan is in the way. */
    boolean set(Entity entity, List<Integer> hours, ResourceLocation source);

    /** Sends them back to their usual day. */
    boolean clear(Entity entity, ResourceLocation source);

    /** Whether the keeper of the villager's Shift Board, and every guard, lets this player change their shifts. */
    boolean mayChange(ServerPlayer player, Entity villager);

    /** Every guard has to agree before a player can change a villager's shifts. */
    Subscription addGuard(ShiftGuard guard);
}
