package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric ScreenEvents: tick and remove (26.x keeps the current screen in Gui). */
@Mixin(Gui.class)
abstract class FabricGuiScreenMixin {
    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;tick()V"))
    private void keystone$tick(Screen s) { ScreenHooks.beforeTick(s); s.tick(); ScreenHooks.afterTick(s); }
    @Redirect(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
    private void keystone$removed(Screen s) { ScreenHooks.remove(s); s.removed(); }
}
