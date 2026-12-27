package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.1 keeps the open screen on {@link Minecraft}. 26.2 moved it to {@code Gui},
 * which ScreenLifecycleMixin and {@link FabricGuiScreenMixin} cover. Applied only before 26.2.
 */
@Mixin(Minecraft.class)
abstract class MinecraftScreenLifecycleMixin {
    @Shadow public Screen screen;
    @Shadow public abstract void setScreen(Screen screen);
    private boolean ks$redirecting;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void keystone$opening(Screen next, CallbackInfo ci) {
        if (ks$redirecting) return;
        Object replacement = dev.keystone.compat.ScreenHooks.opening(screen, next);
        if (replacement == dev.keystone.compat.ScreenHooks.KEEP) { ci.cancel(); return; }
        if (replacement != next) {
            ci.cancel();
            ks$redirecting = true;
            try { setScreen((Screen) replacement); } finally { ks$redirecting = false; }
        }
    }

    @Redirect(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
    private void keystone$removed(Screen current) {
        ScreenHooks.remove(current);
        dev.keystone.compat.ScreenHooks.closing(current);
        current.removed();
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;tick()V"))
    private void keystone$tick(Screen current) {
        ScreenHooks.beforeTick(current);
        current.tick();
        ScreenHooks.afterTick(current);
    }
}
