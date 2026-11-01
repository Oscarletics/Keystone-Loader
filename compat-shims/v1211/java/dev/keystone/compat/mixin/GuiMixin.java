package dev.keystone.compat.mixin;

import dev.keystone.compat.ClientVersionHooks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    /** NeoForge adds these to Gui; HUD layers of converted mods read and bump them. */
    public int leftHeight = 39, rightHeight = 39;
    @Inject(method = "render", at = @At("HEAD"))
    private void keystone$resetHeights(GuiGraphics g, DeltaTracker t, CallbackInfo ci) { leftHeight = 39; rightHeight = 39; }
    @Inject(method = "render", at = @At("TAIL"))
    private void keystone$hud(GuiGraphics g, DeltaTracker t, CallbackInfo ci) { ClientVersionHooks.hud(g, t); }
}
