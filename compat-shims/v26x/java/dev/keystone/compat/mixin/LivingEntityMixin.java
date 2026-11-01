package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true) // 26.x: server-side damage
    private void keystone$hurt(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!GameHooks.damage((LivingEntity) (Object) this, source, amount)) cir.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void keystone$die(DamageSource source, CallbackInfo ci) { GameHooks.death((LivingEntity) (Object) this, source); }
}
