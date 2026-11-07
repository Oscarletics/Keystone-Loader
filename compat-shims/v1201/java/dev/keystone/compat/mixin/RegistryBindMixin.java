package dev.keystone.compat.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.20.1 binds holder values at registration already; this numbers late block and fluid states (GameHooks.registered). */
@Mixin(MappedRegistry.class)
abstract class RegistryBindMixin<T> {
    @Inject(method = "register(Lnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lcom/mojang/serialization/Lifecycle;)Lnet/minecraft/core/Holder$Reference;", at = @At("RETURN"))
    private void keystone$states(ResourceKey<T> key, T value, Lifecycle l, CallbackInfoReturnable<Holder.Reference<T>> cir) { dev.keystone.compat.GameHooks.registered(key, value); }
}
