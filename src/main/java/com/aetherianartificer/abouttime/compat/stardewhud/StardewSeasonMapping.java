package com.aetherianartificer.abouttime.compat.stardewhud;

public final class StardewSeasonMapping {
    private StardewSeasonMapping() {}

    public static int indexFromKey(String key) {
        if (key == null || key.isEmpty()) return -1;
        if (key.endsWith(".spring")) return 0;
        if (key.endsWith(".summer")) return 1;
        if (key.endsWith(".autumn") || key.endsWith(".fall")) return 2;
        if (key.endsWith(".winter")) return 3;
        return -1;
    }
}
