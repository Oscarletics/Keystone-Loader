package dev.keystone.compat.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Worlds using mod worldgen data count as stable, as on Fabric and NeoForge; vanilla would call them experimental
 * and ask for a backup every time they open.
 */
@Mixin(PrimaryLevelData.class)
abstract class WorldLifecycleMixin {
    @Inject(method = "worldGenSettingsLifecycle", at = @At("RETURN"), cancellable = true, require = 0)
    private void keystone$stable(CallbackInfoReturnable<Lifecycle> cir) {
        if (cir.getReturnValue() != Lifecycle.stable() && !dev.keystone.loader.compat.CompatSupport.loaded().isEmpty()) cir.setReturnValue(Lifecycle.stable());
    }
}
