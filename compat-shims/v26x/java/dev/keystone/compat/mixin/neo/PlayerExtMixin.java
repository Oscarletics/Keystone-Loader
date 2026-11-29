package dev.keystone.compat.mixin.neo;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.extensions.IPlayerExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Player gets NeoForge's IPlayerExtension methods and the forced pose NeoForge patches in (kept until cleared). */
@Mixin(Player.class)
abstract class PlayerExtMixin implements IPlayerExtension {
    @Unique private Pose keystone$forcedPose;
    public void setForcedPose(Pose pose) { keystone$forcedPose = pose; }
    public Pose getForcedPose() { return keystone$forcedPose; }
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void keystone$forcedPose(CallbackInfo ci) {
        if (keystone$forcedPose != null) { ((Player) (Object) this).setPose(keystone$forcedPose); ci.cancel(); }
    }
}
