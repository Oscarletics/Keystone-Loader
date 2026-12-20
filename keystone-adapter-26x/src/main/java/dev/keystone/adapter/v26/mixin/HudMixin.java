package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.HudHooks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3 HUD: draw Keystone overlays. The compat layer cancels {@code extractRenderState} at HEAD
 * to composite NeoForge GUI layers, so this hook must also be at HEAD (TAIL would never run).
 */
@Mixin(Hud.class)
public abstract class HudMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), require = 0)
    private void keystone$hud(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        HudHooks.renderExtractor(g);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), require = 0)
    private void keystone$hud264(GuiGraphicsExtractor g, CallbackInfo ci) {
        HudHooks.renderExtractor(g);
    }
}
