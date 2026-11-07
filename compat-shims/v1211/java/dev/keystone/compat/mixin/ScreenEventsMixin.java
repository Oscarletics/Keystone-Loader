package dev.keystone.compat.mixin;

import dev.keystone.compat.ScreenHooks;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge ScreenEvent.Init / Render / BackgroundRendered / CharacterTyped / KeyReleased on every screen. */
@Mixin(Screen.class)
abstract class ScreenEventsMixin {
    @Shadow @Final private List<GuiEventListener> children;
    @Shadow @Final private List<NarratableEntry> narratables;
    @Shadow @Final private List<Renderable> renderables;
    @Shadow protected abstract void removeWidget(GuiEventListener l);
    @Shadow protected abstract void init();
    @Shadow protected abstract void setInitialFocus();

    @Shadow protected net.minecraft.client.Minecraft minecraft;
    /** NeoForge addition. */
    public net.minecraft.client.Minecraft getMinecraft() { return minecraft; }

    private Screen ks$self() { return (Screen) (Object) this; }
    private void ks$add(GuiEventListener l) {
        if (l instanceof Renderable r) renderables.add(r);
        if (l instanceof NarratableEntry n) narratables.add(n);
        children.add(l);
    }

    @Redirect(method = {"init(Lnet/minecraft/client/Minecraft;II)V", "rebuildWidgets"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init()V"))
    private void keystone$initPre(Screen s) {
        if (!ScreenHooks.initPre(s, children, this::ks$add, this::removeWidget)) init();
    }
    @Inject(method = {"init(Lnet/minecraft/client/Minecraft;II)V", "rebuildWidgets"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;setInitialFocus()V", shift = At.Shift.AFTER))
    private void keystone$initPost(CallbackInfo ci) { ScreenHooks.initPost(ks$self(), children, this::ks$add, this::removeWidget); }

    @Redirect(method = "renderWithTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void keystone$render(Screen s, GuiGraphics g, int x, int y, float pt) {
        if (!ScreenHooks.renderPre(s, g, x, y, pt)) s.render(g, x, y, pt);
        ScreenHooks.renderPost(s, g, x, y, pt);
    }
    @Inject(method = "renderBackground", at = @At("TAIL"))
    private void keystone$bg(GuiGraphics g, int x, int y, float pt, CallbackInfo ci) { ScreenHooks.background(ks$self(), g); }

    /** Screen has no charTyped/keyReleased of its own (interface defaults); these mirror the defaults plus events. */
    public boolean charTyped(char c, int m) {
        Screen s = ks$self();
        if (ScreenHooks.charPre(s, c, m)) return true;
        GuiEventListener f = ks$self().getFocused();
        boolean r = f != null && f.charTyped(c, m);
        if (!r) ScreenHooks.charPost(s, c, m);
        return r;
    }
    public boolean keyReleased(int k, int sc, int m) {
        Screen s = ks$self();
        if (ScreenHooks.keyReleasedPre(s, k, sc, m)) return true;
        GuiEventListener f = ks$self().getFocused();
        boolean r = f != null && f.keyReleased(k, sc, m);
        return r || ScreenHooks.keyReleasedPost(s, k, sc, m);
    }
}
