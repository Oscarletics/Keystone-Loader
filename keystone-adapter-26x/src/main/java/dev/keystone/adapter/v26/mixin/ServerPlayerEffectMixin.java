package dev.keystone.adapter.v26.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skip effect-sync packets when the player has no connection (offline / smoke fake player). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEffectMixin extends LivingEntity {
    @Shadow public ServerGamePacketListenerImpl connection;

    protected ServerPlayerEffectMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onEffectAdded", at = @At("HEAD"), cancellable = true)
    private void keystone$offlineEffectAdded(MobEffectInstance inst, Entity source, CallbackInfo ci) {
        if (this.connection == null) {
            super.onEffectAdded(inst, source);
            ci.cancel();
        }
    }

    @Inject(method = "onEffectUpdated", at = @At("HEAD"), cancellable = true)
    private void keystone$offlineEffectUpdated(MobEffectInstance inst, boolean t, Entity source, CallbackInfo ci) {
        if (this.connection == null) {
            super.onEffectUpdated(inst, t, source);
            ci.cancel();
        }
    }

    @Inject(method = "onEffectsRemoved", at = @At("HEAD"), cancellable = true)
    private void keystone$offlineEffectsRemoved(java.util.Collection<MobEffectInstance> effects, CallbackInfo ci) {
        if (this.connection == null) {
            super.onEffectsRemoved(effects);
            ci.cancel();
        }
    }
}
