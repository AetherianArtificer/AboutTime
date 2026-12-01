package com.aetherianartificer.abouttime.mixin.compat.timekeeper;

import com.aetherianartificer.abouttime.compat.timekeeper.TimekeeperDateFormat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "net.lunakibby.timekeeper.procedures.QueryProcDayProcedure",
        "net.lunakibby.timekeeper.procedures.QueryProcDayFullProcedure"
})
public class TimekeeperQueryProcMixin {

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void abouttime$sendDate(LevelAccessor level, Entity actor, CallbackInfo ci) {
        if (!(actor instanceof Player player)) return;
        if (player.level().isClientSide()) {
            ci.cancel();
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        player.displayClientMessage(TimekeeperDateFormat.chatComponent(server), true);
        ci.cancel();
    }
}
