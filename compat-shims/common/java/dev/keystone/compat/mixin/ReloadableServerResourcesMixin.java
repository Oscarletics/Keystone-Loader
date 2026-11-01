package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ReloadableServerResources.class)
abstract class ReloadableServerResourcesMixin {
    @Inject(method = "listeners", at = @At("RETURN"), cancellable = true)
    private void keystone$listeners(CallbackInfoReturnable<List<PreparableReloadListener>> cir) { cir.setReturnValue(GameHooks.serverListeners(cir.getReturnValue())); }
}
