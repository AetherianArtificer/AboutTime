package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.api.v1.model.ShiftPlan;
import com.aetherianartificer.abouttime.compat.ModCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/** MCA villagers keep their shifts in Townstead while it has shifts turned on. */
final class TownsteadShifts {
    private static final String MOD_ID = "townstead";
    private static final String API = "com.aetherianartificer.townstead.api.v1.";

    private static boolean resolved;
    @Nullable private static Bridge bridge;

    private record Bridge(Object settings, Method systemEnabled, Object villagers, Method snapshot,
                          Object schedules, Method template, Method setCustomShifts) {}

    private TownsteadShifts() {}

    @Nullable
    private static Bridge bridge() {
        if (!resolved) {
            resolved = true;
            if (ModCompat.isLoaded(MOD_ID)) {
                try {
                    Object api = Class.forName(API + "TownsteadApiV1").getMethod("get").invoke(null);
                    Class<?> settings = Class.forName(API + "SettingsApi");
                    Class<?> villagers = Class.forName(API + "VillagersApi");
                    Class<?> schedules = Class.forName(API + "SchedulesApi");
                    bridge = new Bridge(
                            call(api, "settings"), settings.getMethod("systemEnabled", String.class),
                            call(api, "villagers"), villagers.getMethod("snapshot", Entity.class),
                            call(api, "schedules"), schedules.getMethod("template", MinecraftServer.class, ResourceLocation.class),
                            schedules.getMethod("setCustomShifts", Entity.class, List.class, ResourceLocation.class));
                } catch (ReflectiveOperationException | LinkageError e) {
                    AboutTime.LOGGER.warn("[Compat] This Townstead has no shifts to share: {}", e.toString());
                }
            }
        }
        return bridge;
    }

    static boolean keeps(Entity entity) {
        return plan(entity) != null;
    }

    /** Null when Townstead doesn't keep this one's shifts. */
    @Nullable
    static ShiftPlan plan(Entity entity) {
        Bridge townstead = bridge();
        if (townstead == null || entity.getServer() == null) return null;
        try {
            if (!Boolean.TRUE.equals(townstead.systemEnabled.invoke(townstead.settings, "shifts"))) return null;
            Object villager = ((Optional<?>) townstead.snapshot.invoke(townstead.villagers, entity)).orElse(null);
            if (villager == null || Boolean.TRUE.equals(call(villager, "player"))) return null;
            Object schedule = call(villager, "schedule");
            if (schedule == null) return null;
            boolean weekly = "weekly".equals(call(schedule, "mode"));
            Object hours = call(schedule, "shifts");
            ResourceLocation today = weekly ? ResourceLocation.tryParse((String) call(schedule, "currentTemplateId")) : null;
            if (today != null) {
                Object template = ((Optional<?>) townstead.template.invoke(townstead.schedules, entity.getServer(), today)).orElse(null);
                if (template != null) hours = call(template, "shifts");
            }
            int[] day = Shifts.fromList(((List<?>) hours).stream().map(Integer.class::cast).toList());
            if (day == null) return null;
            boolean custom = weekly || Boolean.TRUE.equals(call(schedule, "customShifts"));
            return new ShiftPlan(Shifts.toList(custom ? day : Shifts.Preset.USUAL.hours()), custom, weekly, MOD_ID);
        } catch (ReflectiveOperationException | RuntimeException e) {
            AboutTime.LOGGER.debug("[Compat] Could not read Townstead shifts", e);
            return null;
        }
    }

    static boolean set(Entity entity, int[] hours, ResourceLocation source) {
        Bridge townstead = bridge();
        if (townstead == null) return false;
        try {
            Object result = townstead.setCustomShifts.invoke(townstead.schedules, entity, Shifts.toList(hours), source);
            return Boolean.TRUE.equals(call(result, "applied"));
        } catch (ReflectiveOperationException e) {
            AboutTime.LOGGER.warn("[Compat] Could not change Townstead shifts: {}", e.toString());
            return false;
        }
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        Class<?> type = target.getClass();
        Method found = type.getMethod(method);
        for (Class<?> api : type.getInterfaces()) {
            if (api.getName().startsWith(API)) found = api.getMethod(method);
        }
        return found.invoke(target);
    }
}
