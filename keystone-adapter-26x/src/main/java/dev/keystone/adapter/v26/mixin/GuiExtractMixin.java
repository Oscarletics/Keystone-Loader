package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.HudHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fallback for 26.x clients that extract HUD state from {@code Gui} rather than {@code Hud}. */
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class GuiExtractMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void keystone$hud(CallbackInfo ci) {
        // Signature varies; without a graphics argument there is nothing to draw here.
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"), require = 0)
    private void keystone$hudExtract(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        HudHooks.renderExtractor(g);
    }
}
