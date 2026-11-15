package dev.keystone.compat.mixin.neo;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge's ReloadableServerResources.getRegistryLookup(), and the resources whose listeners are being collected
 * (for AddServerReloadListenersEvent and the listeners' registry context, see NeoForgeRuntime.reloadListeners).
 */
@Mixin(ReloadableServerResources.class)
abstract class ReloadableServerResourcesExtMixin {
    @Shadow @Final private ReloadableServerRegistries.Holder fullRegistryHolder;
    public HolderLookup.Provider getRegistryLookup() { return fullRegistryHolder.lookup(); }
    @Inject(method = "listeners", at = @At("HEAD"))
    private void keystone$collecting(CallbackInfoReturnable<?> cir) { dev.keystone.compat.neoforge.ReloadContext.collecting((ReloadableServerResources) (Object) this); }
}
