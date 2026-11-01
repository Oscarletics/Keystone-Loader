package net.minecraftforge.client.event;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.eventbus.api.*;
/** Keystone fires Post for each vanilla overlay id once per frame, after the vanilla HUD; Pre is fired but cannot hide vanilla parts. */
public abstract class RenderGuiOverlayEvent extends Event {
    private final Window window; private final GuiGraphics g; private final float pt; private final NamedGuiOverlay overlay;
    protected RenderGuiOverlayEvent(Window w, GuiGraphics g, float pt, NamedGuiOverlay o) { window = w; this.g = g; this.pt = pt; overlay = o; }
    public Window getWindow() { return window; }
    public GuiGraphics getGuiGraphics() { return g; }
    public float getPartialTick() { return pt; }
    public NamedGuiOverlay getOverlay() { return overlay; }
    @Cancelable public static class Pre extends RenderGuiOverlayEvent { public Pre(Window w, GuiGraphics g, float pt, NamedGuiOverlay o) { super(w, g, pt, o); } }
    public static class Post extends RenderGuiOverlayEvent { public Post(Window w, GuiGraphics g, float pt, NamedGuiOverlay o) { super(w, g, pt, o); } }
}
