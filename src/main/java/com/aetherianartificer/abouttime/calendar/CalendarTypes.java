package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.calendar.types.EclipticMath;
import com.aetherianartificer.abouttime.calendar.types.SereneMath;
import com.aetherianartificer.abouttime.calendar.types.TfcMath;
import com.aetherianartificer.abouttime.calendar.types.VanillaMath;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CalendarTypes {
    private static final Map<ResourceLocation, CalendarType> TYPES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, ResourceLocation> PROFILE_DRIVERS = new ConcurrentHashMap<>();

    static {
        register(new VanillaMath());
        register(new SereneMath());
        register(new TfcMath());
        register(new EclipticMath());

        registerProfileDriver(CalendarCompat.sereneId(), SereneMath.ID);
        registerProfileDriver(CalendarCompat.tfcId(), TfcMath.ID);
        registerProfileDriver(CalendarCompat.eclipticId(), EclipticMath.ID);
    }

    private CalendarTypes() {}

    public static void register(CalendarType type) {
        if (type != null && type.id() != null) {
            TYPES.put(type.id(), type);
        }
    }

    public static void registerProfileDriver(ResourceLocation profileId, ResourceLocation driverId) {
        if (profileId != null && driverId != null) {
            PROFILE_DRIVERS.put(profileId, driverId);
        }
    }

    @Nullable
    public static CalendarType byId(ResourceLocation id) {
        return id == null ? null : TYPES.get(id);
    }

    public static CalendarType resolveDriverFor(@Nullable ResourceLocation profileId) {
        if (profileId != null) {
            ResourceLocation canon = CalendarCompat.canonicalize(profileId);
            ResourceLocation driverId = PROFILE_DRIVERS.get(profileId);
            if (driverId == null && canon != null) driverId = PROFILE_DRIVERS.get(canon);
            if (driverId != null) {
                CalendarType t = TYPES.get(driverId);
                if (t != null) return t;
            }
        }
        return TYPES.get(VanillaMath.ID);
    }
}
