package dev.keystone.compat.mixin.neo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.keystone.compat.neoforge.NeoHooks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Player's own actuallyHurt (LivingDamageEvent.Pre/Post) and PlayerInteractEvent.EntityInteract (both sides, as NeoForge). */
@Mixin(Player.class)
abstract class PlayerEventsMixin {
    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float keystone$damagePre(float reduced, DamageSource source, float original) { return NeoHooks.damagePre((Player) (Object) this, source, original, reduced); }

    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setHealth(F)V", shift = At.Shift.AFTER))
    private void keystone$damagePost(DamageSource source, float amount, CallbackInfo ci) { NeoHooks.damagePost((Player) (Object) this); }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void keystone$entityInteract(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        if (self.isSpectator()) return;
        InteractionResult r = NeoHooks.entityInteract(self, target, hand);
        if (r != null) cir.setReturnValue(r);
    }
}
