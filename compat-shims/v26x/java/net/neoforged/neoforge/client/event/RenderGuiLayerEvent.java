package net.neoforged.neoforge.client.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;

/** Fired before and after an individual HUD layer is extracted. */
public abstract class RenderGuiLayerEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;
    private final DeltaTracker partialTick;
    private final Identifier name;
    private final GuiLayer layer;
    protected RenderGuiLayerEvent(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick, Identifier name, GuiLayer layer) {
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
        this.name = name;
        this.layer = layer;
    }
    public GuiGraphicsExtractor getGuiGraphics() { return guiGraphics; }
    public DeltaTracker getPartialTick() { return partialTick; }
    public Identifier getName() { return name; }
    public GuiLayer getLayer() { return layer; }

    public static class Pre extends RenderGuiLayerEvent implements ICancellableEvent {
        public Pre(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick, Identifier name, GuiLayer layer) {
            super(guiGraphics, partialTick, name, layer);
        }
    }
    public static class Post extends RenderGuiLayerEvent {
        public Post(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick, Identifier name, GuiLayer layer) {
            super(guiGraphics, partialTick, name, layer);
        }
    }
}
