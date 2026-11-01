package net.minecraftforge.client.gui.overlay;

import net.minecraft.resources.ResourceLocation;
public class GuiOverlayManager {
    public static NamedGuiOverlay findOverlay(ResourceLocation id) { return new NamedGuiOverlay(id, (g, gg, pt, w, h) -> {}); }
    public static java.util.List<NamedGuiOverlay> getOverlays() { java.util.List<NamedGuiOverlay> l = new java.util.ArrayList<>(); for (VanillaGuiOverlay v : VanillaGuiOverlay.values()) l.add(v.type()); return l; }
}
