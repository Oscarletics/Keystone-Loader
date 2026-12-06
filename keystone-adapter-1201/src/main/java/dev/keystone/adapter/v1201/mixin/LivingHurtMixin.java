package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Hooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingHurtMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float keystone$modifyDamage(float amount, DamageSource source) {
        Float v = Hooks.onDamage((LivingEntity) (Object) this, source, amount);
        return v == null ? amount : v;
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void keystone$cancelDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.consumeDamageCancel()) cir.setReturnValue(false);
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void keystone$afterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue()) && !((LivingEntity) (Object) this).level().isClientSide()) Hooks.afterDamage((LivingEntity) (Object) this, source);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void keystone$die(DamageSource source, CallbackInfo ci) {
        Hooks.onDeath((LivingEntity) (Object) this, source);
    }
}
