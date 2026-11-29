package dev.keystone.compat.mixin;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mod registries keep their entries and tags under data/<ns>/<registry ns>/<registry path>, as on NeoForge and Fabric. */
@Mixin(Registries.class)
public abstract class RegistriesDirPathMixin {
    @Inject(method = "registryDirPath", at = @At("HEAD"), cancellable = true)
    private static void keystone$namespaced(ResourceKey<? extends Registry<?>> key, CallbackInfoReturnable<String> cir) {
        String ns = key.identifier().getNamespace();
        if (!ns.equals("minecraft")) cir.setReturnValue(ns + "/" + key.identifier().getPath());
    }
}
