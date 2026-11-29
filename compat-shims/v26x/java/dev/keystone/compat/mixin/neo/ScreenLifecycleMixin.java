package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ScreenEvent.Opening / Closing. On 26.x the current screen lives on {@link Gui}, not Minecraft. */
@Mixin(Gui.class)
abstract class ScreenLifecycleMixin {
    @Shadow private Screen screen;
    @Shadow public abstract void setScreen(Screen s);
    private boolean ks$redirecting;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void keystone$opening(Screen next, CallbackInfo ci) {
        if (ks$redirecting) return;
        Object r = ScreenHooks.opening(screen, next);
        if (r == ScreenHooks.KEEP) { ci.cancel(); return; }
        if (r != next) {
            ci.cancel();
            ks$redirecting = true;
            try { setScreen((Screen) r); } finally { ks$redirecting = false; }
        }
    }
    @Inject(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
    private void keystone$closing(Screen next, CallbackInfo ci) { ScreenHooks.closing(screen); }
}
