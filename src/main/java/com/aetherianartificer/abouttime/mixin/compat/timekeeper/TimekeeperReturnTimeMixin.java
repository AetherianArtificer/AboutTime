package com.aetherianartificer.abouttime.mixin.compat.timekeeper;

import com.aetherianartificer.abouttime.compat.timekeeper.TimekeeperDateFormat;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.lunakibby.timekeeper.procedures.ReturnVanillaTimeProcedure")
public class TimekeeperReturnTimeMixin {

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void abouttime$returnDate(LevelAccessor level, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(TimekeeperDateFormat.tooltipString());
    }
}
