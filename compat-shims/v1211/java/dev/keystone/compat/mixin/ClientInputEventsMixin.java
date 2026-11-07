package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * ScreenEvent mouse events, posted where vanilla hands mouse input to the open screen (as NeoForge does), so they fire
 * for every screen whatever it overrides.
 */
@Mixin(MouseHandler.class)
abstract class ClientInputEventsMixin {
    @Redirect(method = "lambda$onPress$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(DDI)Z"))
    private static boolean keystone$click(Screen s, double x, double y, int b) {
        if (ScreenHooks.mousePressedPre(s, x, y, b)) return true;
        return ScreenHooks.mousePressedPost(s, x, y, b, s.mouseClicked(x, y, b));
    }
    @Redirect(method = "lambda$onPress$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(DDI)Z"))
    private static boolean keystone$release(Screen s, double x, double y, int b) {
        if (ScreenHooks.mouseReleasedPre(s, x, y, b)) return true;
        return ScreenHooks.mouseReleasedPost(s, x, y, b, s.mouseReleased(x, y, b));
    }
    @Redirect(method = "lambda$handleAccumulatedMovement$11", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(DDIDD)Z"))
    private boolean keystone$drag(Screen s, double x, double y, int b, double dx, double dy) {
        if (ScreenHooks.mouseDraggedPre(s, x, y, b, dx, dy)) return true;
        boolean r = s.mouseDragged(x, y, b, dx, dy);
        if (!r) ScreenHooks.mouseDraggedPost(s, x, y, b, dx, dy);
        return r;
    }
    @Redirect(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean keystone$scroll(Screen s, double x, double y, double sx, double sy) {
        if (ScreenHooks.scrolledPre(s, x, y, sx, sy)) return true;
        boolean r = s.mouseScrolled(x, y, sx, sy);
        if (!r) ScreenHooks.scrolledPost(s, x, y, sx, sy);
        return r;
    }
}
