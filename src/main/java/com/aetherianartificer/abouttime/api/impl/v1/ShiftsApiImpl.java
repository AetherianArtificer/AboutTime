package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.ShiftsApi;
import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.model.ShiftPlan;
import com.aetherianartificer.abouttime.shift.ShiftBoardServer;
import com.aetherianartificer.abouttime.shift.ShiftSavedData;
import com.aetherianartificer.abouttime.shift.Shifts;
import com.aetherianartificer.abouttime.shift.VillagerShifts;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class ShiftsApiImpl implements ShiftsApi {
    @Override
    public ShiftPlan plan(Entity entity) {
        return VillagerShifts.plan(entity);
    }

    @Override
    public Optional<List<Integer>> stored(MinecraftServer server, UUID who) {
        return Optional.ofNullable(ShiftSavedData.get(server).get(who)).map(Shifts::toList);
    }

    @Override
    public boolean set(Entity entity, List<Integer> hours, ResourceLocation source) {
        int[] day = Shifts.fromList(hours);
        return day != null && VillagerShifts.set(entity, day, source);
    }

    @Override
    public boolean clear(Entity entity, ResourceLocation source) {
        return VillagerShifts.clear(entity, source);
    }

    @Override
    public boolean mayChange(ServerPlayer player, Entity villager) {
        return VillagerShifts.mayChange(player, villager) && ShiftBoardServer.mayChange(player, villager);
    }

    @Override
    public Subscription addGuard(ShiftGuard guard) {
        return VillagerShifts.addGuard(guard);
    }
}
