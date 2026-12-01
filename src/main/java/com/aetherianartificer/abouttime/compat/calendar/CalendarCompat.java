package com.aetherianartificer.abouttime.compat.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class CalendarCompat {
    public static final String SERENE_MOD_ID = "sereneseasons";
    public static final String TFC_MOD_ID = "tfc";
    public static final String ECLIPTIC_MOD_ID = "eclipticseasons";

    public static final String CALENDAR_NAMESPACE = AboutTime.MOD_ID;
    public static final String LEGACY_CALENDAR_NAMESPACE = "townstead_calendar";

    private static final ResourceLocation VANILLA_ID = DataPackLang.rl(CALENDAR_NAMESPACE, "default");
    private static final ResourceLocation SERENE_ID = DataPackLang.rl(CALENDAR_NAMESPACE, "serene");
    private static final ResourceLocation TFC_ID = DataPackLang.rl(CALENDAR_NAMESPACE, "tfc");
    private static final ResourceLocation ECLIPTIC_ID = DataPackLang.rl(CALENDAR_NAMESPACE, "ecliptic");

    private CalendarCompat() {}

    public static ResourceLocation resolveAutoId() {
        if (ModCompat.isLoaded(TFC_MOD_ID)) return TFC_ID;
        if (ModCompat.isLoaded(SERENE_MOD_ID) && !isSereneApiStub()) return SERENE_ID;
        if (ModCompat.isLoaded(ECLIPTIC_MOD_ID)) return ECLIPTIC_ID;
        return VANILLA_ID;
    }

    public static @Nullable ResourceLocation canonicalize(@Nullable ResourceLocation id) {
        if (id == null) return null;
        if (LEGACY_CALENDAR_NAMESPACE.equals(id.getNamespace())) {
            return DataPackLang.rl(CALENDAR_NAMESPACE, id.getPath());
        }
        return id;
    }

    private static volatile Boolean sereneApiStub;

    // Ecliptic's compat addon registers under mod id "sereneseasons"; skip it so Ecliptic's 24 solar terms win.
    public static boolean isSereneApiStub() {
        Boolean stub = sereneApiStub;
        if (stub == null) {
            try {
                Class.forName("com.teamtea.eclipticseasons_serene_compatibility.SereneCompatibility", false,
                        CalendarCompat.class.getClassLoader());
                stub = true;
            } catch (ClassNotFoundException | LinkageError e) {
                stub = false;
            }
            sereneApiStub = stub;
        }
        return stub;
    }

    public static boolean isSeasonalModLoaded() {
        return ModCompat.isLoaded(TFC_MOD_ID)
                || ModCompat.isLoaded(SERENE_MOD_ID)
                || ModCompat.isLoaded(ECLIPTIC_MOD_ID);
    }

    public static ResourceLocation vanillaId() { return VANILLA_ID; }
    public static ResourceLocation sereneId() { return SERENE_ID; }
    public static ResourceLocation tfcId() { return TFC_ID; }
    public static ResourceLocation eclipticId() { return ECLIPTIC_ID; }
}
