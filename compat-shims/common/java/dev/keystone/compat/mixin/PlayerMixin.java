package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void keystone$attack(Entity target, CallbackInfo ci) { if (GameHooks.attackEntity((Player) (Object) this, target)) ci.cancel(); }
}
