package dev.keystone.adapter.v26;

import dev.keystone.api.gui.HudContext;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.text.Text;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Dispatches registered HUD overlays. Called from version-specific mixins. */
public final class HudHooks {
    private HudHooks() {}
    private static boolean loggedError;

    public static void renderExtractor(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (hidden(mc)) return;
        HudContext ctx = new HudContext() {
            @Override public int width() { return g.guiWidth(); }
            @Override public int height() { return g.guiHeight(); }
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }
            @Override public void text(int x, int y, Text text) { text(x, y, text, 0xFFFFFFFF); }
            @Override public void text(int x, int y, Text text, int argb) { g.text(mc.font, Wrappers.text(text), x, y, argb); }
        };
        dispatch(ctx);
    }

    /** Fallback when the running 26.x client still has {@code Gui.render(GuiGraphics, ...)}. */
    public static void renderGraphics(Object graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (hidden(mc)) return;
        // Reflective fill/drawString so this class still compiles against 26.3 (no GuiGraphics render path).
        HudContext ctx = new HudContext() {
            int w() {
                try { return (Integer) graphics.getClass().getMethod("guiWidth").invoke(graphics); }
                catch (ReflectiveOperationException e) { return mc.getWindow().getGuiScaledWidth(); }
            }
            int h() {
                try { return (Integer) graphics.getClass().getMethod("guiHeight").invoke(graphics); }
                catch (ReflectiveOperationException e) { return mc.getWindow().getGuiScaledHeight(); }
            }
            @Override public int width() { return w(); }
            @Override public int height() { return h(); }
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) {
                try { graphics.getClass().getMethod("fill", int.class, int.class, int.class, int.class, int.class)
                        .invoke(graphics, x1, y1, x2, y2, argb); }
                catch (ReflectiveOperationException ignored) {}
            }
            @Override public void text(int x, int y, Text text) { text(x, y, text, 0xFFFFFFFF); }
            @Override public void text(int x, int y, Text text, int argb) {
                try {
                    graphics.getClass().getMethod("drawString", net.minecraft.client.gui.Font.class,
                                    net.minecraft.network.chat.Component.class, int.class, int.class, int.class)
                            .invoke(graphics, mc.font, Wrappers.text(text), x, y, argb);
                } catch (ReflectiveOperationException ignored) {}
            }
        };
        dispatch(ctx);
    }

    private static boolean hidden(Minecraft mc) {
        try {
            var f = mc.options.getClass().getField("hideGui");
            return Boolean.TRUE.equals(f.get(mc.options));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    static void dispatch(HudContext ctx) {
        for (HudOverlay o : Menus26.overlays()) {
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
