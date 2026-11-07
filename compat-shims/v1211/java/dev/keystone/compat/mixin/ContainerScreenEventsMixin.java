package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ContainerScreenEvent.Render and the mouse/key ScreenEvents for container screens (where JEI's overlay lives). */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerScreenEventsMixin {
    @org.spongepowered.asm.mixin.Shadow protected int leftPos, topPos, imageWidth, imageHeight;
    @org.spongepowered.asm.mixin.Shadow protected net.minecraft.world.inventory.Slot hoveredSlot;
    /** NeoForge additions. */
    public int getGuiLeft() { return leftPos; }
    public int getGuiTop() { return topPos; }
    public int getXSize() { return imageWidth; }
    public int getYSize() { return imageHeight; }
    public net.minecraft.world.inventory.Slot getSlotUnderMouse() { return hoveredSlot; }

    private Screen ks$s() { return (Screen) (Object) this; }

    @Inject(method = "renderBackground", at = @At("TAIL"))
    private void keystone$bg(GuiGraphics g, int x, int y, float pt, CallbackInfo ci) { ScreenHooks.containerBg((AbstractContainerScreen<?>) (Object) this, g, x, y); }
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V", shift = At.Shift.AFTER))
    private void keystone$fg(GuiGraphics g, int x, int y, float pt, CallbackInfo ci) { ScreenHooks.containerFg((AbstractContainerScreen<?>) (Object) this, g, x, y); }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void keystone$clickPre(double x, double y, int b, CallbackInfoReturnable<Boolean> cir) { if (ScreenHooks.mousePressedPre(ks$s(), x, y, b)) cir.setReturnValue(true); }
    @Inject(method = "mouseClicked", at = @At("RETURN"), cancellable = true)
    private void keystone$clickPost(double x, double y, int b, CallbackInfoReturnable<Boolean> cir) { cir.setReturnValue(ScreenHooks.mousePressedPost(ks$s(), x, y, b, cir.getReturnValueZ())); }
    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void keystone$relPre(double x, double y, int b, CallbackInfoReturnable<Boolean> cir) { if (ScreenHooks.mouseReleasedPre(ks$s(), x, y, b)) cir.setReturnValue(true); }
    @Inject(method = "mouseReleased", at = @At("RETURN"), cancellable = true)
    private void keystone$relPost(double x, double y, int b, CallbackInfoReturnable<Boolean> cir) { cir.setReturnValue(ScreenHooks.mouseReleasedPost(ks$s(), x, y, b, cir.getReturnValueZ())); }
    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void keystone$dragPre(double x, double y, int b, double dx, double dy, CallbackInfoReturnable<Boolean> cir) { if (ScreenHooks.mouseDraggedPre(ks$s(), x, y, b, dx, dy)) cir.setReturnValue(true); }
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void keystone$keyPre(int k, int sc, int m, CallbackInfoReturnable<Boolean> cir) { if (ScreenHooks.keyPressedPre(ks$s(), k, sc, m)) cir.setReturnValue(true); }
    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void keystone$keyPost(int k, int sc, int m, CallbackInfoReturnable<Boolean> cir) { if (!cir.getReturnValueZ() && ScreenHooks.keyPressedPost(ks$s(), k, sc, m)) cir.setReturnValue(true); }
}
