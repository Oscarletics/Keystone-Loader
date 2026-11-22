package net.neoforged.neoforge.client.event;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Screen events posted by Keystone's client screen hooks ({@link dev.keystone.compat.ScreenHooks}). */
public abstract class ScreenEvent extends Event {
    private final Screen screen;
    protected ScreenEvent(Screen screen) { this.screen = screen; }
    public Screen getScreen() { return screen; }

    public static abstract class Init extends ScreenEvent {
        private final List<GuiEventListener> list;
        private final Consumer<GuiEventListener> add, remove;
        protected Init(Screen s, List<GuiEventListener> list, Consumer<GuiEventListener> add, Consumer<GuiEventListener> remove) {
            super(s); this.list = list; this.add = add; this.remove = remove;
        }
        public List<GuiEventListener> getListenersList() { return list; }
        public void addListener(GuiEventListener l) { add.accept(l); }
        public void removeListener(GuiEventListener l) { remove.accept(l); }
        public static class Pre extends Init implements ICancellableEvent {
            public Pre(Screen s, List<GuiEventListener> l, Consumer<GuiEventListener> a, Consumer<GuiEventListener> r) { super(s, l, a, r); }
        }
        public static class Post extends Init {
            public Post(Screen s, List<GuiEventListener> l, Consumer<GuiEventListener> a, Consumer<GuiEventListener> r) { super(s, l, a, r); }
        }
    }

    public static abstract class Render extends ScreenEvent {
        private final GuiGraphicsExtractor g;
        private final int x, y;
        private final float pt;
        protected Render(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { super(s); this.g = g; this.x = x; this.y = y; this.pt = pt; }
        public GuiGraphicsExtractor getGuiGraphics() { return g; }
        public int getMouseX() { return x; }
        public int getMouseY() { return y; }
        public float getPartialTick() { return pt; }
        public static class Pre extends Render implements ICancellableEvent {
            public Pre(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { super(s, g, x, y, pt); }
        }
        public static class Post extends Render {
            public Post(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { super(s, g, x, y, pt); }
        }
        public static class Background extends Render {
            public Background(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { super(s, g, x, y, pt); }
        }
        public static class Foreground extends Render {
            public Foreground(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { super(s, g, x, y, pt); }
        }
    }

    public static class Opening extends ScreenEvent implements ICancellableEvent {
        private final Screen current;
        private Screen next;
        public Opening(Screen current, Screen next) { super(next); this.current = current; this.next = next; }
        public Screen getCurrentScreen() { return current; }
        public Screen getNewScreen() { return next; }
        public void setNewScreen(Screen s) { next = s; }
    }

    public static class Closing extends ScreenEvent {
        public Closing(Screen s) { super(s); }
    }

    public static abstract class KeyInput extends ScreenEvent {
        private final KeyEvent event;
        protected KeyInput(Screen s, KeyEvent event) { super(s); this.event = event; }
        public KeyEvent getKeyEvent() { return event; }
        public int getKey() { return event.key(); }
        public int getKeycode() { return event.keycode(); }
        public int getModifiers() { return event.modifiers(); }
    }
    public static abstract class KeyPressed extends KeyInput {
        protected KeyPressed(Screen s, KeyEvent e) { super(s, e); }
        public static class Pre extends KeyPressed implements ICancellableEvent { public Pre(Screen s, KeyEvent e) { super(s, e); } }
        public static class Post extends KeyPressed implements ICancellableEvent { public Post(Screen s, KeyEvent e) { super(s, e); } }
    }
    public static abstract class KeyReleased extends KeyInput {
        protected KeyReleased(Screen s, KeyEvent e) { super(s, e); }
        public static class Pre extends KeyReleased implements ICancellableEvent { public Pre(Screen s, KeyEvent e) { super(s, e); } }
        public static class Post extends KeyReleased implements ICancellableEvent { public Post(Screen s, KeyEvent e) { super(s, e); } }
    }
    public static abstract class CharacterTyped extends ScreenEvent {
        private final CharacterEvent event;
        protected CharacterTyped(Screen s, CharacterEvent event) { super(s); this.event = event; }
        public CharacterEvent getCharacterEvent() { return event; }
        public int getCodePoint() { return event.codepoint(); }
        public static class Pre extends CharacterTyped implements ICancellableEvent { public Pre(Screen s, CharacterEvent e) { super(s, e); } }
        public static class Post extends CharacterTyped { public Post(Screen s, CharacterEvent e) { super(s, e); } }
    }

    public static abstract class MouseInput extends ScreenEvent {
        private final double x, y;
        protected MouseInput(Screen s, double x, double y) { super(s); this.x = x; this.y = y; }
        public double getMouseX() { return x; }
        public double getMouseY() { return y; }
    }
    public static abstract class MouseButtonPressed extends MouseInput {
        private final MouseButtonEvent event;
        private final boolean doubleClick;
        public MouseButtonPressed(Screen s, MouseButtonEvent event, boolean doubleClick) {
            super(s, event.x(), event.y()); this.event = event; this.doubleClick = doubleClick;
        }
        public MouseButtonEvent getMouseButtonEvent() { return event; }
        public int getButton() { return event.button(); }
        public boolean isDoubleClick() { return doubleClick; }
        public static class Pre extends MouseButtonPressed implements ICancellableEvent {
            public Pre(Screen s, MouseButtonEvent e, boolean doubleClick) { super(s, e, doubleClick); }
        }
        public static class Post extends MouseButtonPressed {
            private final boolean handled;
            private Result result = Result.DEFAULT;
            public Post(Screen s, MouseButtonEvent e, boolean doubleClick, boolean handled) { super(s, e, doubleClick); this.handled = handled; }
            public boolean wasClickHandled() { return handled; }
            public void setResult(Result r) { result = r; }
            public Result getResult() { return result; }
            public boolean getClickResult() { return result == Result.FORCE_HANDLED || (result == Result.DEFAULT && handled); }
            public enum Result { FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED }
        }
    }
    public static abstract class MouseButtonReleased extends MouseInput {
        private final MouseButtonEvent event;
        public MouseButtonReleased(Screen s, MouseButtonEvent event) { super(s, event.x(), event.y()); this.event = event; }
        public MouseButtonEvent getMouseButtonEvent() { return event; }
        public int getButton() { return event.button(); }
        public static class Pre extends MouseButtonReleased implements ICancellableEvent { public Pre(Screen s, MouseButtonEvent e) { super(s, e); } }
        public static class Post extends MouseButtonReleased {
            private final boolean handled;
            private Result result = Result.DEFAULT;
            public Post(Screen s, MouseButtonEvent e, boolean handled) { super(s, e); this.handled = handled; }
            public boolean wasReleaseHandled() { return handled; }
            public void setResult(Result r) { result = r; }
            public Result getResult() { return result; }
            public boolean getReleaseResult() { return result == Result.FORCE_HANDLED || (result == Result.DEFAULT && handled); }
            public enum Result { FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED }
        }
    }
    public static abstract class MouseDragged extends MouseInput {
        private final MouseButtonEvent event;
        private final double dx, dy;
        public MouseDragged(Screen s, MouseButtonEvent event, double dx, double dy) {
            super(s, event.x(), event.y()); this.event = event; this.dx = dx; this.dy = dy;
        }
        public MouseButtonEvent getMouseButtonEvent() { return event; }
        public int getMouseButton() { return event.button(); }
        public double getDragX() { return dx; }
        public double getDragY() { return dy; }
        public static class Pre extends MouseDragged implements ICancellableEvent { public Pre(Screen s, MouseButtonEvent e, double dx, double dy) { super(s, e, dx, dy); } }
        public static class Post extends MouseDragged { public Post(Screen s, MouseButtonEvent e, double dx, double dy) { super(s, e, dx, dy); } }
    }
    public static abstract class MouseScrolled extends MouseInput {
        private final double scrollX, scrollY;
        public MouseScrolled(Screen s, double x, double y, double scrollX, double scrollY) { super(s, x, y); this.scrollX = scrollX; this.scrollY = scrollY; }
        public double getScrollDeltaX() { return scrollX; }
        public double getScrollDeltaY() { return scrollY; }
        public static class Pre extends MouseScrolled implements ICancellableEvent { public Pre(Screen s, double x, double y, double sx, double sy) { super(s, x, y, sx, sy); } }
        public static class Post extends MouseScrolled { public Post(Screen s, double x, double y, double sx, double sy) { super(s, x, y, sx, sy); } }
    }
}
