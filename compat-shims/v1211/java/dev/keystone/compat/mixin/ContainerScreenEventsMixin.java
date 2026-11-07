package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ContainerScreenEvent.Render (input events are posted from MouseHandler/KeyboardHandler, as on NeoForge). */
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

}
