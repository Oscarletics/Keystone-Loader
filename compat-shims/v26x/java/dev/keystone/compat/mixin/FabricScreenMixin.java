package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric ScreenEvents: init and extract (render) phases. */
@Mixin(Screen.class)
abstract class FabricScreenMixin {
    @Inject(method = "init(II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init()V"))
    private void keystone$beforeInit(int w, int h, CallbackInfo ci) { ScreenHooks.beforeInit((Screen) (Object) this, w, h); }
    @Inject(method = "init(II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init()V", shift = At.Shift.AFTER))
    private void keystone$afterInit(int w, int h, CallbackInfo ci) { ScreenHooks.afterInit((Screen) (Object) this, w, h); }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void keystone$beforeExtract(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) {
        if (ScreenHooks.beforeExtract((Screen) (Object) this, g, x, y, d)) ci.cancel();
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER))
    private void keystone$afterBackground(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterBackground((Screen) (Object) this, g, x, y, d); }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER))
    private void keystone$afterForeground(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterForeground((Screen) (Object) this, g, x, y, d); }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    private void keystone$afterExtract(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterExtract((Screen) (Object) this, g, x, y, d); }
}
