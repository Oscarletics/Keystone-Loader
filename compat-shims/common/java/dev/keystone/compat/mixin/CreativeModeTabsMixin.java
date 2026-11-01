package dev.keystone.compat.mixin;

import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips vanilla's "one tab per position" check once converted mods add tabs: Fabric and NeoForge page extra tabs,
 * Keystone does not yet, so several mod tabs share the last slot instead of crashing the game at startup.
 */
@Mixin(CreativeModeTabs.class)
abstract class CreativeModeTabsMixin {
    @Inject(method = "validate", at = @At("HEAD"), cancellable = true, require = 0)
    private static void keystone$lenient(CallbackInfo ci) {
        if (!dev.keystone.loader.compat.CompatSupport.loaded().isEmpty()) ci.cancel();
    }
}
