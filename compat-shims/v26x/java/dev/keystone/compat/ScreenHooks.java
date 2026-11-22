package dev.keystone.compat;

import java.util.ArrayList;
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
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client screen hooks posted as NeoForge events. No-ops until the NeoForge runtime turns them on.
 */
public final class ScreenHooks {
    private ScreenHooks() {}
    public static volatile boolean neo;

    private static <T extends Event> T post(T e) { return NeoForge.EVENT_BUS.post(e); }
    private static boolean canceled(Event e) { return e instanceof ICancellableEvent c && c.isCanceled(); }

    @SuppressWarnings("unchecked")
    private static List<GuiEventListener> listeners(Screen s) { return (List<GuiEventListener>) s.children(); }
    private static Consumer<GuiEventListener> adder(Screen s) {
        return l -> {
            try { Screen.class.getDeclaredMethod("addRenderableWidget", net.minecraft.client.gui.components.events.GuiEventListener.class).invoke(s, l); }
            catch (ReflectiveOperationException e) { listeners(s).add(l); }
        };
    }
    private static Consumer<GuiEventListener> remover(Screen s) {
        return l -> {
            try { Screen.class.getMethod("removeWidget", net.minecraft.client.gui.components.events.GuiEventListener.class).invoke(s, l); }
            catch (ReflectiveOperationException e) { listeners(s).remove(l); }
        };
    }

    public static boolean initPre(Screen s) { return neo && canceled(post(new ScreenEvent.Init.Pre(s, listeners(s), adder(s), remover(s)))); }
    public static void initPost(Screen s) { if (neo) post(new ScreenEvent.Init.Post(s, listeners(s), adder(s), remover(s))); }
    public static boolean renderPre(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { return neo && canceled(post(new ScreenEvent.Render.Pre(s, g, x, y, pt))); }
    public static void renderPost(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { if (neo) post(new ScreenEvent.Render.Post(s, g, x, y, pt)); }
    public static void background(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { if (neo) post(new ScreenEvent.Render.Background(s, g, x, y, pt)); }
    public static void foreground(Screen s, GuiGraphicsExtractor g, int x, int y, float pt) { if (neo) post(new ScreenEvent.Render.Foreground(s, g, x, y, pt)); }

    public static boolean mousePressedPre(Screen s, MouseButtonEvent e, boolean dbl) { return neo && canceled(post(new ScreenEvent.MouseButtonPressed.Pre(s, e, dbl))); }
    public static boolean mousePressedPost(Screen s, MouseButtonEvent e, boolean dbl, boolean handled) {
        return neo ? post(new ScreenEvent.MouseButtonPressed.Post(s, e, dbl, handled)).getClickResult() : handled;
    }
    public static boolean mouseReleasedPre(Screen s, MouseButtonEvent e) { return neo && canceled(post(new ScreenEvent.MouseButtonReleased.Pre(s, e))); }
    public static boolean mouseReleasedPost(Screen s, MouseButtonEvent e, boolean handled) {
        return neo ? post(new ScreenEvent.MouseButtonReleased.Post(s, e, handled)).getReleaseResult() : handled;
    }
    public static boolean mouseDraggedPre(Screen s, MouseButtonEvent e, double dx, double dy) { return neo && canceled(post(new ScreenEvent.MouseDragged.Pre(s, e, dx, dy))); }
    public static void mouseDraggedPost(Screen s, MouseButtonEvent e, double dx, double dy) { if (neo) post(new ScreenEvent.MouseDragged.Post(s, e, dx, dy)); }
    public static boolean scrolledPre(Screen s, double x, double y, double sx, double sy) { return neo && canceled(post(new ScreenEvent.MouseScrolled.Pre(s, x, y, sx, sy))); }
    public static void scrolledPost(Screen s, double x, double y, double sx, double sy) { if (neo) post(new ScreenEvent.MouseScrolled.Post(s, x, y, sx, sy)); }
    public static boolean keyPressedPre(Screen s, KeyEvent e) { return neo && canceled(post(new ScreenEvent.KeyPressed.Pre(s, e))); }
    public static boolean keyPressedPost(Screen s, KeyEvent e) { return neo && canceled(post(new ScreenEvent.KeyPressed.Post(s, e))); }
    public static boolean keyReleasedPre(Screen s, KeyEvent e) { return neo && canceled(post(new ScreenEvent.KeyReleased.Pre(s, e))); }
    public static boolean keyReleasedPost(Screen s, KeyEvent e) { return neo && canceled(post(new ScreenEvent.KeyReleased.Post(s, e))); }
    public static boolean charPre(Screen s, CharacterEvent e) { return neo && canceled(post(new ScreenEvent.CharacterTyped.Pre(s, e))); }
    public static void charPost(Screen s, CharacterEvent e) { if (neo) post(new ScreenEvent.CharacterTyped.Post(s, e)); }

    public static final Object KEEP = new Object();
    public static Object opening(Screen current, Screen next) {
        if (!neo || next == null) return next;
        ScreenEvent.Opening e = post(new ScreenEvent.Opening(current, next));
        return e.isCanceled() ? KEEP : e.getNewScreen();
    }
    public static void closing(Screen s) { if (neo && s != null) post(new ScreenEvent.Closing(s)); }
}
