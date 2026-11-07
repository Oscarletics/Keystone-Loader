package net.neoforged.neoforge.client.event;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Screen events, posted by Keystone's client screen hooks (ScreenHooks). Keystone implementation of NeoForge's API. */
public abstract class ScreenEvent extends Event {
    private final Screen screen;
    protected ScreenEvent(Screen screen) { this.screen = screen; }
    public Screen getScreen() { return screen; }

    public static abstract class Init extends ScreenEvent {
        private final List<GuiEventListener> list; private final Consumer<GuiEventListener> add, remove;
        protected Init(Screen s, List<GuiEventListener> list, Consumer<GuiEventListener> add, Consumer<GuiEventListener> remove) { super(s); this.list = list; this.add = add; this.remove = remove; }
        public List<GuiEventListener> getListenersList() { return list; }
        public void addListener(GuiEventListener l) { add.accept(l); }
        public void removeListener(GuiEventListener l) { remove.accept(l); }
        public static class Pre extends Init implements ICancellableEvent { public Pre(Screen s, List<GuiEventListener> l, Consumer<GuiEventListener> a, Consumer<GuiEventListener> r) { super(s, l, a, r); } }
        public static class Post extends Init { public Post(Screen s, List<GuiEventListener> l, Consumer<GuiEventListener> a, Consumer<GuiEventListener> r) { super(s, l, a, r); } }
    }

    public static abstract class Render extends ScreenEvent {
        private final GuiGraphics g; private final int x, y; private final float pt;
        protected Render(Screen s, GuiGraphics g, int x, int y, float pt) { super(s); this.g = g; this.x = x; this.y = y; this.pt = pt; }
        public GuiGraphics getGuiGraphics() { return g; }
        public int getMouseX() { return x; }
        public int getMouseY() { return y; }
        public float getPartialTick() { return pt; }
        public static class Pre extends Render implements ICancellableEvent { public Pre(Screen s, GuiGraphics g, int x, int y, float pt) { super(s, g, x, y, pt); } }
        public static class Post extends Render { public Post(Screen s, GuiGraphics g, int x, int y, float pt) { super(s, g, x, y, pt); } }
    }

    public static class BackgroundRendered extends ScreenEvent {
        private final GuiGraphics g;
        public BackgroundRendered(Screen s, GuiGraphics g) { super(s); this.g = g; }
        public GuiGraphics getGuiGraphics() { return g; }
    }

    public static class RenderInventoryMobEffects extends ScreenEvent implements ICancellableEvent {
        private final int space; private boolean compact; private int offset;
        public RenderInventoryMobEffects(Screen s, int availableSpace, boolean compact, int horizontalOffset) { super(s); space = availableSpace; this.compact = compact; offset = horizontalOffset; }
        public int getAvailableSpace() { return space; }
        public boolean isCompact() { return compact; }
        public int getHorizontalOffset() { return offset; }
        public void setHorizontalOffset(int o) { offset = o; }
        public void addHorizontalOffset(int o) { offset += o; }
        public void setCompact(boolean c) { compact = c; }
    }

    private static abstract class MouseInput extends ScreenEvent {
        private final double x, y;
        protected MouseInput(Screen s, double x, double y) { super(s); this.x = x; this.y = y; }
        public double getMouseX() { return x; }
        public double getMouseY() { return y; }
    }

    public static abstract class MouseButtonPressed extends MouseInput {
        private final int button;
        public MouseButtonPressed(Screen s, double x, double y, int button) { super(s, x, y); this.button = button; }
        public int getButton() { return button; }
        public static class Pre extends MouseButtonPressed implements ICancellableEvent { public Pre(Screen s, double x, double y, int b) { super(s, x, y, b); } }
        public static class Post extends MouseButtonPressed {
            private final boolean handled; private Result result = Result.DEFAULT;
            public Post(Screen s, double x, double y, int b, boolean handled) { super(s, x, y, b); this.handled = handled; }
            public boolean wasClickHandled() { return handled; }
            public void setResult(Result r) { result = r; }
            public Result getResult() { return result; }
            public boolean getClickResult() { return result == Result.FORCE_HANDLED || result == Result.DEFAULT && handled; }
            public enum Result { FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED }
        }
    }

    public static abstract class MouseButtonReleased extends MouseInput {
        private final int button;
        public MouseButtonReleased(Screen s, double x, double y, int button) { super(s, x, y); this.button = button; }
        public int getButton() { return button; }
        public static class Pre extends MouseButtonReleased implements ICancellableEvent { public Pre(Screen s, double x, double y, int b) { super(s, x, y, b); } }
        public static class Post extends MouseButtonReleased {
            private final boolean handled; private Result result = Result.DEFAULT;
            public Post(Screen s, double x, double y, int b, boolean handled) { super(s, x, y, b); this.handled = handled; }
            public boolean wasReleaseHandled() { return handled; }
            public void setResult(Result r) { result = r; }
            public Result getResult() { return result; }
            public boolean getReleaseResult() { return result == Result.FORCE_HANDLED || result == Result.DEFAULT && handled; }
            public enum Result { FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED }
        }
    }

    public static abstract class MouseDragged extends MouseInput {
        private final int button; private final double dx, dy;
        public MouseDragged(Screen s, double x, double y, int button, double dx, double dy) { super(s, x, y); this.button = button; this.dx = dx; this.dy = dy; }
        public int getMouseButton() { return button; }
        public double getDragX() { return dx; }
        public double getDragY() { return dy; }
        public static class Pre extends MouseDragged implements ICancellableEvent { public Pre(Screen s, double x, double y, int b, double dx, double dy) { super(s, x, y, b, dx, dy); } }
        public static class Post extends MouseDragged { public Post(Screen s, double x, double y, int b, double dx, double dy) { super(s, x, y, b, dx, dy); } }
    }

    public static abstract class MouseScrolled extends MouseInput {
        private final double sx, sy;
        public MouseScrolled(Screen s, double x, double y, double sx, double sy) { super(s, x, y); this.sx = sx; this.sy = sy; }
        public double getScrollDeltaX() { return sx; }
        public double getScrollDeltaY() { return sy; }
        public static class Pre extends MouseScrolled implements ICancellableEvent { public Pre(Screen s, double x, double y, double sx, double sy) { super(s, x, y, sx, sy); } }
        public static class Post extends MouseScrolled { public Post(Screen s, double x, double y, double sx, double sy) { super(s, x, y, sx, sy); } }
    }

    private static abstract class KeyInput extends ScreenEvent {
        private final int key, scan, mods;
        protected KeyInput(Screen s, int key, int scan, int mods) { super(s); this.key = key; this.scan = scan; this.mods = mods; }
        public int getKeyCode() { return key; }
        public int getScanCode() { return scan; }
        public int getModifiers() { return mods; }
    }

    public static abstract class KeyPressed extends KeyInput {
        public KeyPressed(Screen s, int k, int sc, int m) { super(s, k, sc, m); }
        public static class Pre extends KeyPressed implements ICancellableEvent { public Pre(Screen s, int k, int sc, int m) { super(s, k, sc, m); } }
        public static class Post extends KeyPressed implements ICancellableEvent { public Post(Screen s, int k, int sc, int m) { super(s, k, sc, m); } }
    }

    public static abstract class KeyReleased extends KeyInput {
        public KeyReleased(Screen s, int k, int sc, int m) { super(s, k, sc, m); }
        public static class Pre extends KeyReleased implements ICancellableEvent { public Pre(Screen s, int k, int sc, int m) { super(s, k, sc, m); } }
        public static class Post extends KeyReleased implements ICancellableEvent { public Post(Screen s, int k, int sc, int m) { super(s, k, sc, m); } }
    }

    public static abstract class CharacterTyped extends ScreenEvent {
        private final char c; private final int mods;
        public CharacterTyped(Screen s, char c, int mods) { super(s); this.c = c; this.mods = mods; }
        public char getCodePoint() { return c; }
        public int getModifiers() { return mods; }
        public static class Pre extends CharacterTyped implements ICancellableEvent { public Pre(Screen s, char c, int m) { super(s, c, m); } }
        public static class Post extends CharacterTyped { public Post(Screen s, char c, int m) { super(s, c, m); } }
    }

    public static class Opening extends ScreenEvent implements ICancellableEvent {
        private final Screen current; private Screen next;
        public Opening(Screen current, Screen screen) { super(screen); this.current = current; this.next = screen; }
        public Screen getCurrentScreen() { return current; }
        public Screen getNewScreen() { return next; }
        public void setNewScreen(Screen s) { next = s; }
    }

    public static class Closing extends ScreenEvent { public Closing(Screen s) { super(s); } }
}
