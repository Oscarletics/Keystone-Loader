package dev.keystone.compat;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client screen/recipe hooks posted as NeoForge events. No-ops until the NeoForge runtime turns them on,
 * so Fabric-only installs never load NeoForge classes from these paths.
 */
public final class ScreenHooks {
    private ScreenHooks() {}
    public static volatile boolean neo;

    private static <T extends Event> T post(T e) { return NeoForge.EVENT_BUS.post(e); }
    private static boolean canceled(Event e) { return e instanceof ICancellableEvent c && c.isCanceled(); }

    public static boolean initPre(Screen s, List<GuiEventListener> l, java.util.function.Consumer<GuiEventListener> add, java.util.function.Consumer<GuiEventListener> rem) {
        return neo && canceled(post(new ScreenEvent.Init.Pre(s, l, add, rem)));
    }
    public static void initPost(Screen s, List<GuiEventListener> l, java.util.function.Consumer<GuiEventListener> add, java.util.function.Consumer<GuiEventListener> rem) {
        if (neo) post(new ScreenEvent.Init.Post(s, l, add, rem));
    }
    public static boolean renderPre(Screen s, GuiGraphics g, int x, int y, float pt) { return neo && canceled(post(new ScreenEvent.Render.Pre(s, g, x, y, pt))); }
    public static void renderPost(Screen s, GuiGraphics g, int x, int y, float pt) { if (neo) post(new ScreenEvent.Render.Post(s, g, x, y, pt)); }
    public static void background(Screen s, GuiGraphics g) { if (neo) post(new ScreenEvent.BackgroundRendered(s, g)); }
    public static void containerBg(AbstractContainerScreen<?> s, GuiGraphics g, int x, int y) { if (neo) post(new ContainerScreenEvent.Render.Background(s, g, x, y)); }
    public static void containerFg(AbstractContainerScreen<?> s, GuiGraphics g, int x, int y) { if (neo) post(new ContainerScreenEvent.Render.Foreground(s, g, x, y)); }

    public static boolean mousePressedPre(Screen s, double x, double y, int b) { return neo && canceled(post(new ScreenEvent.MouseButtonPressed.Pre(s, x, y, b))); }
    public static boolean mousePressedPost(Screen s, double x, double y, int b, boolean handled) { return neo ? post(new ScreenEvent.MouseButtonPressed.Post(s, x, y, b, handled)).getClickResult() : handled; }
    public static boolean mouseReleasedPre(Screen s, double x, double y, int b) { return neo && canceled(post(new ScreenEvent.MouseButtonReleased.Pre(s, x, y, b))); }
    public static boolean mouseReleasedPost(Screen s, double x, double y, int b, boolean handled) { return neo ? post(new ScreenEvent.MouseButtonReleased.Post(s, x, y, b, handled)).getReleaseResult() : handled; }
    public static boolean mouseDraggedPre(Screen s, double x, double y, int b, double dx, double dy) { return neo && canceled(post(new ScreenEvent.MouseDragged.Pre(s, x, y, b, dx, dy))); }
    public static void mouseDraggedPost(Screen s, double x, double y, int b, double dx, double dy) { if (neo) post(new ScreenEvent.MouseDragged.Post(s, x, y, b, dx, dy)); }
    public static boolean scrolledPre(Screen s, double x, double y, double sx, double sy) { return neo && canceled(post(new ScreenEvent.MouseScrolled.Pre(s, x, y, sx, sy))); }
    public static void scrolledPost(Screen s, double x, double y, double sx, double sy) { if (neo) post(new ScreenEvent.MouseScrolled.Post(s, x, y, sx, sy)); }
    public static boolean keyPressedPre(Screen s, int k, int sc, int m) { return neo && canceled(post(new ScreenEvent.KeyPressed.Pre(s, k, sc, m))); }
    public static boolean keyPressedPost(Screen s, int k, int sc, int m) { return neo && canceled(post(new ScreenEvent.KeyPressed.Post(s, k, sc, m))); }
    public static boolean keyReleasedPre(Screen s, int k, int sc, int m) { return neo && canceled(post(new ScreenEvent.KeyReleased.Pre(s, k, sc, m))); }
    public static boolean keyReleasedPost(Screen s, int k, int sc, int m) { return neo && canceled(post(new ScreenEvent.KeyReleased.Post(s, k, sc, m))); }
    public static boolean charPre(Screen s, char c, int m) { return neo && canceled(post(new ScreenEvent.CharacterTyped.Pre(s, c, m))); }
    public static void charPost(Screen s, char c, int m) { if (neo) post(new ScreenEvent.CharacterTyped.Post(s, c, m)); }

    /** @return the screen to open instead, {@code current}'s sentinel {@link #KEEP} when canceled, or {@code next} unchanged */
    public static final Object KEEP = new Object();
    public static Object opening(Screen current, Screen next) {
        if (!neo || next == null) return next;
        ScreenEvent.Opening e = post(new ScreenEvent.Opening(current, next));
        return e.isCanceled() ? KEEP : e.getNewScreen();
    }
    public static void closing(Screen s) { if (neo && s != null) post(new ScreenEvent.Closing(s)); }
    public static void recipesUpdated(RecipeManager rm) { if (neo) post(new RecipesUpdatedEvent(rm)); }
}
