package dev.keystone.compat.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Binds a holder's value as soon as it is registered, as NeoForge does (vanilla waits for the registry to freeze),
 * so NeoForge mods can read {@code Attributes.MAX_HEALTH.value()} or earlier entries while registering.
 */
@Mixin(MappedRegistry.class)
abstract class RegistryBindMixin<T> {
    @Inject(method = "register(Lnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lnet/minecraft/core/RegistrationInfo;)Lnet/minecraft/core/Holder$Reference;", at = @At("RETURN"))
    private void keystone$bind(ResourceKey<T> key, T value, RegistrationInfo info, CallbackInfoReturnable<Holder.Reference<T>> cir) {
        Holder.Reference<T> h = cir.getReturnValue();
        if (h != null && !h.isBound()) h.bindValue(value);
    }
}
