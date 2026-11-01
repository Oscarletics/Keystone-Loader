package dev.keystone.compat.mixin;

import dev.keystone.compat.ClientVersionHooks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void keystone$hud(GuiGraphics g, float partialTick, CallbackInfo ci) { ClientVersionHooks.hud(g, partialTick); }
}
