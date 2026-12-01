package com.aetherianartificer.abouttime.compat;

import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.neoforged.fml.ModList;
//?} else if forge {
/*import net.minecraftforge.fml.ModList;
*///?}

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ModCompat {
    private static final Map<String, Boolean> LOADED_CACHE = new ConcurrentHashMap<>();

    private ModCompat() {}

    public static boolean isLoaded(String modId) {
        if (modId == null || modId.isBlank()) return false;
        ModList mods = ModList.get();
        if (mods == null) return false;
        return LOADED_CACHE.computeIfAbsent(modId, mods::isLoaded);
    }

    public static @Nullable String version(String modId) {
        ModList mods = ModList.get();
        if (mods == null) return null;
        return mods.getModContainerById(modId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse(null);
    }

    public static boolean anyLoaded(List<String> modIds) {
        if (modIds == null) return false;
        for (String id : modIds) {
            if (isLoaded(id)) return true;
        }
        return false;
    }
}
