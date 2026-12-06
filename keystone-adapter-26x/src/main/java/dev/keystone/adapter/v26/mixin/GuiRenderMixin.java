package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.HudHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fallback for earlier 26.x clients that still render the HUD through {@code Gui.render}. */
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class GuiRenderMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"), require = 0)
    private void keystone$hud(Object graphics, Object delta, CallbackInfo ci) {
        HudHooks.renderGraphics(graphics);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", at = @At("TAIL"), require = 0)
    private void keystone$hudFloat(Object graphics, float partial, CallbackInfo ci) {
        HudHooks.renderGraphics(graphics);
    }
}
