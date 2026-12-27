package dev.keystone.compat.neoforge;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
/** Client half of the NeoForge runtime. */
public final class NeoClientHooks {
    private NeoClientHooks() {}
    private static final List<LayeredDraw.Layer> below = new ArrayList<>(), above = new ArrayList<>();
    public static void layer(ResourceLocation id, LayeredDraw.Layer l, boolean low) { (low ? below : above).add(l); }
    private static void draw(List<LayeredDraw.Layer> ls, net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.DeltaTracker t) {
        for (Iterator<LayeredDraw.Layer> it = ls.iterator(); it.hasNext(); ) {
            LayeredDraw.Layer l = it.next();
            try { l.render(g, t); } catch (Throwable e) {
                dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(e);
                it.remove();
                org.apache.logging.log4j.LogManager.getLogger("Keystone").error("HUD layer of a converted mod failed and was turned off", e);
            }
        }
    }
    static void install() {
        dev.keystone.compat.ClientVersionHooks.loaderHud = (g, pt) -> {
            if (below.isEmpty() && above.isEmpty()) return;
            net.minecraft.client.DeltaTracker t = Minecraft.getInstance().getTimer();
            draw(below, g, t); draw(above, g, t);
        };
    }
}
