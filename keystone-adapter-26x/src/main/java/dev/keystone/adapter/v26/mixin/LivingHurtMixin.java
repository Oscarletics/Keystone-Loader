package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Hooks;
import net.minecraft.server.level.ServerLevel;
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
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float keystone$modifyDamage(float amount, ServerLevel level, DamageSource source) {
        Float v = Hooks.onDamage((LivingEntity) (Object) this, source, amount);
        return v == null ? amount : v;
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void keystone$cancelDamage(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Hooks.consumeDamageCancel()) cir.setReturnValue(false);
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void keystone$afterHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) Hooks.afterDamage((LivingEntity) (Object) this, source);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void keystone$die(DamageSource source, CallbackInfo ci) {
        Hooks.onDeath((LivingEntity) (Object) this, source);
    }
}
