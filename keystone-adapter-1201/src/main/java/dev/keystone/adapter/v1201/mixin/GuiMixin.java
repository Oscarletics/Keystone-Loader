package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.HudHooks;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draw Keystone HUD overlays after the vanilla HUD. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", at = @At("TAIL"))
    private void keystone$hud(net.minecraft.client.gui.GuiGraphics g, float partial, CallbackInfo ci) {
        HudHooks.renderGraphics(g);
    }
}
