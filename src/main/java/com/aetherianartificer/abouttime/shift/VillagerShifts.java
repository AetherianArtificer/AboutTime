package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.impl.v1.AboutTimeEvents;
import com.aetherianartificer.abouttime.api.v1.ShiftsApi.ShiftGuard;
import com.aetherianartificer.abouttime.api.v1.Subscription;
import com.aetherianartificer.abouttime.api.v1.event.ShiftsChangedEvent;
import com.aetherianartificer.abouttime.api.v1.model.ShiftPlan;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Schedule;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;

public final class VillagerShifts {
    private static final int CHECK_EVERY = 20;
    private static final List<ShiftGuard> GUARDS = new CopyOnWriteArrayList<>();

    private VillagerShifts() {}

    public static ShiftPlan plan(Entity entity) {
        ShiftPlan theirs = TownsteadShifts.plan(entity);
        if (theirs != null) return theirs;
        MinecraftServer server = entity.getServer();
        int[] own = server == null ? null : ShiftSavedData.get(server).get(entity.getUUID());
        return new ShiftPlan(Shifts.toList(own != null ? own : Shifts.Preset.USUAL.hours()), own != null, false, AboutTime.MOD_ID);
    }

    public static boolean set(Entity entity, int[] hours, ResourceLocation source) {
        MinecraftServer server = entity.getServer();
        if (server == null || !Shifts.valid(hours)) return false;
        ShiftPlan theirs = TownsteadShifts.plan(entity);
        if (theirs != null) {
            if (theirs.weekly() || !TownsteadShifts.set(entity, hours, source)) return false;
        } else {
            ShiftSavedData.get(server).put(entity.getUUID(), hours);
            if (entity instanceof Villager villager) follow(villager, hours);
        }
        AboutTimeEvents.post(new ShiftsChangedEvent(server, entity.getUUID(), Shifts.toList(hours), source));
        return true;
    }

    public static boolean clear(Entity entity, ResourceLocation source) {
        MinecraftServer server = entity.getServer();
        if (server == null) return false;
        ShiftPlan theirs = TownsteadShifts.plan(entity);
        if (theirs != null) {
            // Townstead can't forget a plan, only write the usual hours.
            if (theirs.weekly() || theirs.custom() && !TownsteadShifts.set(entity, Shifts.Preset.USUAL.hours(), source)) return false;
        } else if (ShiftSavedData.get(server).remove(entity.getUUID()) && entity instanceof Villager villager
                && villager.getBrain().getSchedule() instanceof ShiftSchedule) {
            villager.refreshBrain((ServerLevel) villager.level());
        }
        AboutTimeEvents.post(new ShiftsChangedEvent(server, entity.getUUID(), List.of(), source));
        return true;
    }

    public static boolean mayChange(ServerPlayer player, Entity villager) {
        return GUARDS.stream().allMatch(guard -> guard.mayChange(player, villager));
    }

    public static Subscription addGuard(ShiftGuard guard) {
        GUARDS.add(guard);
        return () -> GUARDS.remove(guard);
    }

    /** Villagers get a fresh brain, and their usual schedule with it, whenever they change jobs, grow up or load in. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_EVERY != 0) return;
        for (Map.Entry<UUID, int[]> entry : ShiftSavedData.get(server).all().entrySet()) {
            for (ServerLevel level : server.getAllLevels()) {
                if (!(level.getEntity(entry.getKey()) instanceof Villager villager)) continue;
                if (!TownsteadShifts.keeps(villager)) follow(villager, entry.getValue());
                break;
            }
        }
    }

    public static void onEntityLeave(Entity entity) {
        if (entity.getRemovalReason() == Entity.RemovalReason.KILLED && entity instanceof Villager && entity.getServer() != null) {
            ShiftSavedData.get(entity.getServer()).remove(entity.getUUID());
        }
    }

    private static void follow(Villager villager, int[] hours) {
        if (villager.isBaby()) return;
        Schedule now = villager.getBrain().getSchedule();
        boolean follows = now instanceof ShiftSchedule ours && ours.follows(hours);
        if (!follows && !isTakenOver(now)) villager.getBrain().setSchedule(new ShiftSchedule(hours));
    }

    /** Other mods give a villager one thing to do all day while they need them, such as a guard on duty or someone exhausted. */
    private static boolean isTakenOver(Schedule schedule) {
        return !(schedule instanceof ShiftSchedule) && IntStream.range(0, Shifts.HOURS)
                .mapToObj(hour -> schedule.getActivityAt(hour * Shifts.TICKS_PER_HOUR)).distinct().count() == 1;
    }
}
