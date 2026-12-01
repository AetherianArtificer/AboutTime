package com.aetherianartificer.abouttime.mixin.compat.stardewhud;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.compat.stardewhud.StardewSeasonMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "wb.stardewhud.hud.components.SeasonComponent")
public class StardewHudSeasonMixin {

    @Inject(method = "calculateSeasonIndex", at = @At("HEAD"),
            cancellable = true, remap = false, require = 0)
    private void abouttime$overrideSeasonIndex(long day, int seasonDays,
                                               CallbackInfoReturnable<Integer> cir) {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null || !snap.hasSeason()) return;
        int idx = StardewSeasonMapping.indexFromKey(snap.seasonKey());
        if (idx >= 0) cir.setReturnValue(idx);
    }
}
