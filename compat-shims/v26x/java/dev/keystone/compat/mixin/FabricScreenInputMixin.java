package dev.keystone.compat.mixin;

import dev.keystone.compat.fabric.ScreenHooks;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric ScreenMouseEvents. */
@Mixin(MouseHandler.class)
abstract class FabricScreenInputMixin {
    @Redirect(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
    private boolean keystone$click(Screen s, MouseButtonEvent e, boolean dbl) { return ScreenHooks.mouseClicked(s, e, dbl); }
    @Redirect(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
    private boolean keystone$release(Screen s, MouseButtonEvent e) { return ScreenHooks.mouseReleased(s, e); }
    @Redirect(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean keystone$scroll(Screen s, double x, double y, double h, double v) { return ScreenHooks.mouseScrolled(s, x, y, h, v); }
    @Redirect(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"))
    private boolean keystone$drag(Screen s, MouseButtonEvent e, double dx, double dy) { return ScreenHooks.mouseDragged(s, e, dx, dy); }
}
