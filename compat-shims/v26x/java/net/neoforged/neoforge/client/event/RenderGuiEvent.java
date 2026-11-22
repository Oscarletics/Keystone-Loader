package net.neoforged.neoforge.client.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired before and after the HUD layer manager renders. */
public abstract class RenderGuiEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;
    private final DeltaTracker partialTick;
    protected RenderGuiEvent(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick) {
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
    }
    public GuiGraphicsExtractor getGuiGraphics() { return guiGraphics; }
    public DeltaTracker getPartialTick() { return partialTick; }

    public static class Pre extends RenderGuiEvent implements ICancellableEvent {
        public Pre(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick) { super(guiGraphics, partialTick); }
    }
    public static class Post extends RenderGuiEvent {
        public Post(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick) { super(guiGraphics, partialTick); }
    }
}
