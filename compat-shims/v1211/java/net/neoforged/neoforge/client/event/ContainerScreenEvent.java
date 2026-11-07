package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.bus.api.Event;

/** Container screen render events (after the background, after the labels). */
public abstract class ContainerScreenEvent extends Event {
    private final AbstractContainerScreen<?> screen;
    protected ContainerScreenEvent(AbstractContainerScreen<?> s) { screen = s; }
    public AbstractContainerScreen<?> getContainerScreen() { return screen; }
    public static abstract class Render extends ContainerScreenEvent {
        private final GuiGraphics g; private final int x, y;
        protected Render(AbstractContainerScreen<?> s, GuiGraphics g, int x, int y) { super(s); this.g = g; this.x = x; this.y = y; }
        public GuiGraphics getGuiGraphics() { return g; }
        public int getMouseX() { return x; }
        public int getMouseY() { return y; }
        public static class Foreground extends Render { public Foreground(AbstractContainerScreen<?> s, GuiGraphics g, int x, int y) { super(s, g, x, y); } }
        public static class Background extends Render { public Background(AbstractContainerScreen<?> s, GuiGraphics g, int x, int y) { super(s, g, x, y); } }
    }
}
