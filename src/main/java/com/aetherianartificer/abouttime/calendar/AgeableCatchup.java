package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.compat.colony.VillagerBirthdays;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;

import java.util.function.Predicate;

public final class AgeableCatchup {

    static final String NBT_KEY_LAST_SEEN = "abouttime.last_seen_world_day";
    static final String LEGACY_NBT_KEY_LAST_SEEN = "townstead.last_seen_world_day";
    static final int TICKS_PER_MC_DAY = 24000;

    private AgeableCatchup() {}

    public static void onEntityJoin(Entity entity, MinecraftServer server) {
        if (server == null) return;
        if (!(entity instanceof AgeableMob mob)) return;
        long currentDay = AboutTimeCalendar.lifeDay(server);
        CompoundTag nbt = mob.getPersistentData();
        if (AboutTimeSettings.ageableCatchup() && !isAgedElsewhere(mob)) {
            Long stored = null;
            if (nbt.contains(NBT_KEY_LAST_SEEN)) {
                stored = nbt.getLong(NBT_KEY_LAST_SEEN);
            } else if (nbt.contains(LEGACY_NBT_KEY_LAST_SEEN)) {
                stored = nbt.getLong(LEGACY_NBT_KEY_LAST_SEEN);
            }
            if (stored != null) {
                long deltaDays = currentDay - stored;
                if (deltaDays > 0L) {
                    advanceBaby(mob, deltaDays * TICKS_PER_MC_DAY);
                }
            }
        }
        nbt.putLong(NBT_KEY_LAST_SEEN, currentDay);
    }

    public static void applyBulkCatchup(MinecraftServer server, int catchupDays) {
        if (server == null || catchupDays <= 0) return;
        if (!AboutTimeSettings.ageableCatchup()) return;
        long deltaTicks = (long) catchupDays * TICKS_PER_MC_DAY;
        long currentDay = AboutTimeCalendar.lifeDay(server);
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof AgeableMob mob) {
                    if (!isAgedElsewhere(mob)) advanceBaby(mob, deltaTicks);
                    mob.getPersistentData().putLong(NBT_KEY_LAST_SEEN, currentDay);
                }
            }
        }
    }

    public static void refreshLastSeenStamps(MinecraftServer server) {
        if (server == null) return;
        long currentDay = AboutTimeCalendar.lifeDay(server);
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof AgeableMob mob) {
                    mob.getPersistentData().putLong(NBT_KEY_LAST_SEEN, currentDay);
                }
            }
        }
    }

    private static boolean isAgedElsewhere(AgeableMob mob) {
        return isAgedElsewhere(mob.getClass().getName(), ModCompat::isLoaded);
    }

    /** Townstead works out an MCA villager's age from its birth, so the days missed already count there. */
    static boolean isAgedElsewhere(String className, Predicate<String> isLoaded) {
        return VillagerBirthdays.isMcaVillager(className) && isLoaded.test("townstead");
    }

    private static void advanceBaby(AgeableMob mob, long deltaTicks) {
        int currentAge = mob.getAge();
        // Positive age is vanilla breeding cooldown; only negative (baby) age grows, clamped at 0.
        if (currentAge >= 0) return;
        long newAgeL = (long) currentAge + deltaTicks;
        int newAge = newAgeL >= 0L ? 0 : (int) newAgeL;
        mob.setAge(newAge);
    }
}
