package dev.keystone.compat.mixin;

import dev.keystone.compat.ContentHooks;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Lets converted mods give their living entities default attributes. */
@Mixin(DefaultAttributes.class)
abstract class DefaultAttributesMixin {
    @Inject(method = "getSupplier", at = @At("HEAD"), cancellable = true)
    private static void keystone$supplier(EntityType<? extends LivingEntity> t, CallbackInfoReturnable<AttributeSupplier> cir) { AttributeSupplier s = ContentHooks.ATTRIBUTES.get(t); if (s != null) cir.setReturnValue(s); }
    @Inject(method = "hasSupplier", at = @At("HEAD"), cancellable = true)
    private static void keystone$has(EntityType<?> t, CallbackInfoReturnable<Boolean> cir) { if (ContentHooks.ATTRIBUTES.containsKey(t)) cir.setReturnValue(true); }
}
