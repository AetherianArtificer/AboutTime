package com.aetherianartificer.abouttime.compat.colony;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarEventJsonLoader;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class VillagerBirthdays {
    private static final String KEY_HAS_BIRTH = "abouttime.has_birthday";
    private static final String KEY_BIRTH_DAY = "abouttime.birth_world_day";
    public static final String SOURCE_ID = "abouttime:villager_birthdays";
    private static final int LOOK_EVERY = 20;
    private static final int NEVER = -LOOK_EVERY;

    private static int lastLook = NEVER;

    private VillagerBirthdays() {}

    public static void register() {
        CalendarMarkers.registerProvider(SOURCE_ID, VillagerBirthdays::collectMonthBirthdays);
    }

    public static void onEntityJoin(Entity entity, MinecraftServer server) {
        if (server == null || !AboutTimeSettings.villagerBirthdays()) return;
        if (!isEligibleCitizen(entity)) return;
        CompoundTag nbt = entity.getPersistentData();
        if (nbt.getBoolean(KEY_HAS_BIRTH)) return;

        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        int dpy = (profile != null && profile.daysPerYear() > 0) ? profile.daysPerYear() : 365;
        Random rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getUUID().getLeastSignificantBits());
        int ageYears = (entity instanceof LivingEntity living && living.isBaby())
                ? 0 : (18 + rng.nextInt(32));
        int dayOffset = rng.nextInt(dpy);
        long birthLifeDay = AboutTimeCalendar.lifeDay(server) - (long) ageYears * dpy - dayOffset;
        nbt.putLong(KEY_BIRTH_DAY, birthLifeDay);
        nbt.putBoolean(KEY_HAS_BIRTH, true);
    }

    public static void onEntityLeave(Entity entity) {
        MinecraftServer server = entity.getServer();
        if (server == null || !AboutTimeSettings.villagerBirthdays() || !isFolk(entity)) return;
        BirthdaySavedData data = BirthdaySavedData.get(server);
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) data.remove(entity.getUUID());
        else remember(entity, data);
    }

    public static void onServerStopping(MinecraftServer server) {
        if (AboutTimeSettings.villagerBirthdays()) rememberLoaded(server);
        lastLook = NEVER;
    }

    /**
     * This year's birthdays for a calendar read at {@code pos}: a village's residents, loaded or not, or outside of
     * villages whoever lives as near as a Shift Board reaches.
     */
    public static List<CalendarMarker> around(ServerLevel level, BlockPos pos, int year) {
        if (!AboutTimeSettings.villagerBirthdays()) return List.of();
        MinecraftServer server = level.getServer();
        int now = server.getTickCount();
        if (now - lastLook >= LOOK_EVERY) {
            lastLook = now;
            rememberLoaded(server);
        }

        TownsteadBridge.Town town = TownsteadBridge.townAt(level, pos);
        String dimension = level.dimension().location().toString();
        List<CalendarMarker> out = new ArrayList<>();
        BirthdaySavedData.get(server).all().forEach((who, birthday) -> {
            boolean shown = town == null ? birthday.livesNear(dimension, pos) : livesIn(level, town, who, birthday);
            CalendarMarker marker = shown ? marker(server, who, birthday, year) : null;
            if (marker != null) out.add(marker);
        });
        return out;
    }

    private static boolean livesIn(ServerLevel level, TownsteadBridge.Town town, UUID who, Birthday birthday) {
        if (birthday.townsfolk()) return town.residents().contains(who);
        if (!birthday.dimension().equals(level.dimension().location().toString())) return false;
        TownsteadBridge.Town theirs = TownsteadBridge.townAt(level, birthday.home());
        return theirs != null && theirs.id().equals(town.id());
    }

    private static void rememberLoaded(MinecraftServer server) {
        BirthdaySavedData data = BirthdaySavedData.get(server);
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (isFolk(entity)) remember(entity, data);
            }
        }
    }

    private static void remember(Entity entity, BirthdaySavedData data) {
        Birthday birthday = read(entity);
        if (birthday != null) data.put(entity.getUUID(), birthday);
    }

    private static List<CalendarMarker> collectMonthBirthdays(MinecraftServer server, int year, int monthIndex) {
        if (!AboutTimeSettings.villagerBirthdays() || server == null) return List.of();
        List<CalendarMarker> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!isFolk(entity) || !seen.add(entity.getUUID())) continue;
                Birthday birthday = read(entity);
                CalendarMarker marker = birthday == null ? null : marker(server, entity.getUUID(), birthday, year);
                if (marker != null && marker.monthIndex() == monthIndex) out.add(marker);
            }
        }
        return out;
    }

    @Nullable
    private static CalendarMarker marker(MinecraftServer server, UUID who, Birthday birthday, int year) {
        CalendarDate born = AboutTimeCalendar.dateOf(server, birthday.lifeDay() + AboutTimeCalendar.lifeEpochShift(server));
        if (born == CalendarDate.UNKNOWN) return null;
        int turning = birthday.bornYear() == Birthday.AGELESS ? 0 : year - birthday.bornYear();
        return CalendarMarker.fromComponents(
                (birthday.townsfolk() ? "townstead:birthday:" : "birthday:") + who,
                SOURCE_ID,
                "birthday",
                Component.translatableWithFallback("abouttime.marker.birthday", "%s's Birthday", birthday.name()),
                turning > 0
                        ? Component.translatableWithFallback("abouttime.marker.birthday_age", "Turning %s", turning)
                        : Component.empty(),
                "minecraft:cake",
                CalendarEventJsonLoader.defaultColorFor("birthday"),
                year, born.monthIndex(), born.dayOfMonth(),
                false
        );
    }

    @Nullable
    private static Birthday read(Entity entity) {
        if (isTownsteads(entity)) return TownsteadBridge.birthday(entity);
        CompoundTag nbt = entity.getPersistentData();
        if (!nbt.getBoolean(KEY_HAS_BIRTH) || !entity.hasCustomName() && !isColonyNpc(entity)) return null;
        GlobalPos home = homeOf(entity);
        return new Birthday(entity.getDisplayName().getString(), nbt.getLong(KEY_BIRTH_DAY), Birthday.AGELESS, false,
                home.dimension().location().toString(), home.pos());
    }

    private static GlobalPos homeOf(Entity entity) {
        GlobalPos here = GlobalPos.of(entity.level().dimension(), entity.blockPosition());
        return entity instanceof Villager villager ? villager.getBrain().getMemory(MemoryModuleType.HOME).orElse(here) : here;
    }

    private static boolean isFolk(Entity entity) {
        return isTownsteads(entity) || isEligibleCitizen(entity);
    }

    /** Townstead's life stages decide when MCA villagers were born. */
    private static boolean isTownsteads(Entity entity) {
        return ModCompat.isLoaded("townstead") && isMcaVillager(entity.getClass().getName());
    }

    private static boolean isEligibleCitizen(Entity entity) {
        if (entity == null) return false;
        if (isTownsteads(entity)) return false;
        if (entity instanceof AbstractVillager) return true;
        return isColonyNpc(entity);
    }

    public static boolean isMcaVillager(String className) {
        return className.contains(".mca.");
    }

    private static boolean isColonyNpc(Entity entity) {
        String cls = entity.getClass().getName();
        return cls.startsWith("de.markusbordihn.easynpc.")
                || cls.contains("villagersreborn")
                || cls.contains("slimpatch")
                || cls.contains("millenaire")
                || cls.contains("towntopia");
    }
}
