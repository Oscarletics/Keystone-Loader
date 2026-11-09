package dev.keystone.compat.mixin.neo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.keystone.compat.neoforge.NeoHooks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge living events: LivingIncomingDamageEvent amount changes, LivingKnockBackEvent, LivingEntityUseItemEvent.Start/Finish, LivingDamageEvent.Pre/Post. */
@Mixin(LivingEntity.class)
abstract class LivingEventsMixin {
    @Shadow public abstract void knockback(double strength, double x, double z);
    @Shadow public abstract int getUseItemRemainingTicks();
    @Unique private boolean keystone$knockback;

    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void keystone$knockback(double strength, double x, double z, CallbackInfo ci) {
        if (keystone$knockback) return;
        LivingKnockBackEvent e = NeoHooks.knockback((LivingEntity) (Object) this, strength, x, z);
        if (e == null) return;
        if (e.isCanceled()) { ci.cancel(); return; }
        if (e.getStrength() != (float) strength || e.getRatioX() != x || e.getRatioZ() != z) {
            ci.cancel();
            keystone$knockback = true;
            try { knockback(e.getStrength(), e.getRatioX(), e.getRatioZ()); } finally { keystone$knockback = false; }
        }
    }

    /** Applies a LivingIncomingDamageEvent.setAmount (the event itself is posted at the head of hurt, by the shared hook). */
    @ModifyVariable(method = "hurt", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;noActionTime:I", opcode = org.objectweb.asm.Opcodes.PUTFIELD), argsOnly = true)
    private float keystone$incomingAmount(float amount) { return NeoHooks.incomingAmount((LivingEntity) (Object) this, amount); }

    @Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
    private void keystone$useStart(InteractionHand hand, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack st = self.getItemInHand(hand);
        if (!st.isEmpty() && !self.isUsingItem() && NeoHooks.useStart(self, st, st.getUseDuration(self))) ci.cancel();
    }

    @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack keystone$useFinish(ItemStack stack, Level level, LivingEntity self, Operation<ItemStack> op) {
        ItemStack before = stack.copy();
        return NeoHooks.useFinish(self, before, getUseItemRemainingTicks(), op.call(stack, level, self));
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float keystone$damagePre(float reduced, DamageSource source, float original) { return NeoHooks.damagePre((LivingEntity) (Object) this, source, original, reduced); }

    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V", shift = At.Shift.AFTER))
    private void keystone$damagePost(DamageSource source, float amount, CallbackInfo ci) { NeoHooks.damagePost((LivingEntity) (Object) this); }
}
