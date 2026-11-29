package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs queued BlockEntity.onLoad calls before the level ticks its block entities. */
@Mixin(Level.class)
abstract class LevelBlockEntityTickMixin {
    @Inject(method = "tickBlockEntities", at = @At("HEAD"))
    private void keystone$freshBlockEntities(CallbackInfo ci) { dev.keystone.compat.neoforge.BlockEntityLoads.tick((Level) (Object) this); }
}
