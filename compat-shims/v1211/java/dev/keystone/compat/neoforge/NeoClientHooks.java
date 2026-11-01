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
    static void install() {
        dev.keystone.compat.ClientVersionHooks.loaderHud = (g, pt) -> {
            if (below.isEmpty() && above.isEmpty()) return;
            net.minecraft.client.DeltaTracker t = Minecraft.getInstance().getTimer();
            for (LayeredDraw.Layer l : below) l.render(g, t);
            for (LayeredDraw.Layer l : above) l.render(g, t);
        };
    }
}
