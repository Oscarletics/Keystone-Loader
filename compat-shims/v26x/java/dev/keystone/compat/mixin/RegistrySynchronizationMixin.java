package dev.keystone.compat.mixin;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RegistrySynchronization.class)
public abstract class RegistrySynchronizationMixin {
    @Shadow @Final @Mutable private static Set<ResourceKey<? extends Registry<?>>> NETWORKABLE_REGISTRIES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void keystone$mutable(CallbackInfo ci) {
        NETWORKABLE_REGISTRIES = new HashSet<>(NETWORKABLE_REGISTRIES);
        dev.keystone.compat.neoforge.DatapackRegistries.networkable = NETWORKABLE_REGISTRIES;
    }
}
