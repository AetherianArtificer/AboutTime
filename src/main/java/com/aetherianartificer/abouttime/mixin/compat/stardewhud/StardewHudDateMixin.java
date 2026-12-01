package com.aetherianartificer.abouttime.mixin.compat.stardewhud;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "wb.stardewhud.hud.components.TimeDisplayComponent", remap = false)
public abstract class StardewHudDateMixin {

    @Shadow private long currentDay;
    @Shadow private String currentWeekdayKey;

    @Inject(method = "update", at = @At("TAIL"), require = 0)
    private void abouttime$overrideDate(Level level, CallbackInfo ci) {
        abouttime$applyDate();
    }

    @Inject(method = "syncWithWorldTime", at = @At("TAIL"), require = 0)
    private void abouttime$overrideDateOnSync(Level level, CallbackInfo ci) {
        abouttime$applyDate();
    }

    @Unique
    private void abouttime$applyDate() {
        CalendarClientStore.Snapshot snap = CalendarClientStore.get();
        if (snap == null) return;
        this.currentDay = snap.dayOfMonth();
        int dow = snap.dayOfWeek();
        if (snap.hasWeekdays() && dow >= 0 && dow < snap.weekdays().size()) {
            this.currentWeekdayKey = snap.weekdays().get(dow).shortComponent().getString();
        }
    }
}
