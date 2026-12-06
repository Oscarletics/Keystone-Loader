package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Entities1201;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DefaultAttributes.class)
public class DefaultAttributesMixin {
    @Inject(method = "getSupplier", at = @At("HEAD"), cancellable = true)
    private static void keystone$getSupplier(EntityType<? extends LivingEntity> type, CallbackInfoReturnable<AttributeSupplier> cir) {
        AttributeSupplier s = Entities1201.ATTRIBUTES.get(type);
        if (s != null) cir.setReturnValue(s);
    }

    @Inject(method = "hasSupplier", at = @At("HEAD"), cancellable = true)
    private static void keystone$hasSupplier(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        if (Entities1201.ATTRIBUTES.containsKey(type)) cir.setReturnValue(true);
    }
}
