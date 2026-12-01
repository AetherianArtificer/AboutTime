package com.aetherianartificer.abouttime.compat.colony;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarEventJsonLoader;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class VillagerBirthdays {
    private static final String KEY_HAS_BIRTH = "abouttime.has_birthday";
    private static final String KEY_BIRTH_DAY = "abouttime.birth_world_day";
    private static final String SOURCE_ID = "abouttime:villager_birthdays";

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

    private static List<CalendarMarker> collectMonthBirthdays(MinecraftServer server, int year, int monthIndex) {
        if (!AboutTimeSettings.villagerBirthdays() || server == null) return List.of();
        long shift = AboutTimeCalendar.lifeEpochShift(server);
        List<CalendarMarker> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();

        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!isEligibleCitizen(entity)) continue;
                if (!seen.add(entity.getUUID())) continue;
                CompoundTag nbt = entity.getPersistentData();
                if (!nbt.getBoolean(KEY_HAS_BIRTH)) continue;
                if (!entity.hasCustomName() && !isColonyNpc(entity)) continue;

                long birthWorldDay = nbt.getLong(KEY_BIRTH_DAY) + shift;
                CalendarDate dob = AboutTimeCalendar.dateOf(server, birthWorldDay);
                if (dob == CalendarDate.UNKNOWN || dob.monthIndex() != monthIndex) continue;

                Component title = Component.translatableWithFallback(
                        "abouttime.marker.birthday", "%s's Birthday", entity.getDisplayName());
                out.add(CalendarMarker.fromComponents(
                        "birthday:" + entity.getUUID(),
                        SOURCE_ID,
                        "birthday",
                        title,
                        Component.empty(),
                        "minecraft:cake",
                        CalendarEventJsonLoader.defaultColorFor("birthday"),
                        year, monthIndex, dob.dayOfMonth(),
                        false
                ));
            }
        }
        return out;
    }

    private static boolean isEligibleCitizen(Entity entity) {
        if (entity == null) return false;
        String cls = entity.getClass().getName();
        // Defer MCA villagers to Townstead when installed so its life-stage system stays authoritative.
        if (ModCompat.isLoaded("townstead") && (cls.contains(".mca.") || cls.startsWith("net.conczin.mca.") || cls.startsWith("forge.net.conczin.mca."))) {
            return false;
        }
        if (entity instanceof AbstractVillager) return true;
        return isColonyNpc(entity);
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
