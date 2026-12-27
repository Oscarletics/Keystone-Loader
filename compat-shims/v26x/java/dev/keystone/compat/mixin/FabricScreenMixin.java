package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.Minecraft;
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

    // 26.1–26.3 pass mouse coordinates. 26.4 dropped them; the single-argument overloads below supply them.
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$beforeExtract(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) {
        if (ScreenHooks.beforeExtract((Screen) (Object) this, g, x, y, d)) ci.cancel();
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER), require = 0)
    private void keystone$afterBackground(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterBackground((Screen) (Object) this, g, x, y, d); }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER), require = 0)
    private void keystone$afterForeground(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterForeground((Screen) (Object) this, g, x, y, d); }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"), require = 0)
    private void keystone$afterExtract(GuiGraphicsExtractor g, int x, int y, float d, CallbackInfo ci) { ScreenHooks.afterExtract((Screen) (Object) this, g, x, y, d); }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$beforeExtract264(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (ScreenHooks.beforeExtract((Screen) (Object) this, g, keystone$mouseX(), keystone$mouseY(), keystone$partial())) ci.cancel();
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.AFTER), require = 0)
    private void keystone$afterBackground264(GuiGraphicsExtractor g, CallbackInfo ci) {
        ScreenHooks.afterBackground((Screen) (Object) this, g, keystone$mouseX(), keystone$mouseY(), keystone$partial());
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.AFTER), require = 0)
    private void keystone$afterForeground264(GuiGraphicsExtractor g, CallbackInfo ci) {
        ScreenHooks.afterForeground((Screen) (Object) this, g, keystone$mouseX(), keystone$mouseY(), keystone$partial());
    }
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"), require = 0)
    private void keystone$afterExtract264(GuiGraphicsExtractor g, CallbackInfo ci) {
        ScreenHooks.afterExtract((Screen) (Object) this, g, keystone$mouseX(), keystone$mouseY(), keystone$partial());
    }

    /** 26.3 and 26.4 both have this. Only the 26.4 injects call it; 26.4 removed {@code xpos()}. */
    private static int keystone$mouseX() {
        Minecraft mc = Minecraft.getInstance();
        return (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
    }
    private static int keystone$mouseY() {
        Minecraft mc = Minecraft.getInstance();
        return (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
    }
    private static float keystone$partial() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }
}
