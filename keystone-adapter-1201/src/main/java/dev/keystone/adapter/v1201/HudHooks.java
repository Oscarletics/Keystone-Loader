package dev.keystone.adapter.v1201;

import dev.keystone.api.gui.HudContext;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.text.Text;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Dispatches registered HUD overlays from a {@code Gui.render} mixin. */
public final class HudHooks {
    private HudHooks() {}
    private static boolean loggedError;

    public static void renderGraphics(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try {
            var f = mc.options.getClass().getField("hideGui");
            if (Boolean.TRUE.equals(f.get(mc.options))) return;
        } catch (ReflectiveOperationException ignored) {}
        HudContext ctx = new HudContext() {
            @Override public int width() { return mc.getWindow().getGuiScaledWidth(); }
            @Override public int height() { return mc.getWindow().getGuiScaledHeight(); }
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }
            @Override public void text(int x, int y, Text text) { text(x, y, text, 0xFFFFFFFF); }
            @Override public void text(int x, int y, Text text, int argb) {
                g.drawString(mc.font, Wrappers.text(text), x, y, argb);
            }
        };
        for (HudOverlay o : Menus1201.overlays()) {
            try { o.render(ctx); }
            catch (Throwable t) {
                if (!loggedError) {
                    loggedError = true;
                    KeystoneLoader.log("HUD overlay failed: " + t);
                }
            }
        }
    }
}
