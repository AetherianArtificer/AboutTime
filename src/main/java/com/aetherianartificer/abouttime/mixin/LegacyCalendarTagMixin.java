package com.aetherianartificer.abouttime.mixin;

//? if forge {
/*import com.aetherianartificer.abouttime.AboutTimeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

// Forge's holder lookups skip aliases, and one unknown id makes a whole tag fail to load.
@Mixin(targets = "net.minecraftforge.registries.NamespacedWrapper", remap = false)
public abstract class LegacyCalendarTagMixin<T> {
    @SuppressWarnings("unchecked")
    @Inject(method = {"m_203636_(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;",
            "getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;"},
            at = @At("RETURN"), cancellable = true, remap = false)
    private void abouttime$renamed(ResourceKey<T> key, CallbackInfoReturnable<Optional<Holder.Reference<T>>> cir) {
        if (cir.getReturnValue().isPresent()) return;
        ResourceKey<T> renamed = AboutTimeRegistry.renamed(key);
        if (renamed != null) cir.setReturnValue(((Registry<T>) (Object) this).getHolder(renamed));
    }
}
*///?} else {
// NeoForge's registries follow aliases here already.
@org.spongepowered.asm.mixin.Mixin(net.minecraft.core.MappedRegistry.class)
public abstract class LegacyCalendarTagMixin {}
//?}
