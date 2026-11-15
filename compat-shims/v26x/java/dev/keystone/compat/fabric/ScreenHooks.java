package dev.keystone.compat.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Keystone's Fabric screen events: per-screen event storage and the calls the client mixins make. Render thread only. */
public final class ScreenHooks {
    private ScreenHooks() {}
    private static final Map<Screen, Map<Class<?>, Event<?>>> EVENTS = new WeakHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T> Event<T> event(Screen s, Class<T> type, Supplier<Event<T>> create) {
        return (Event<T>) EVENTS.computeIfAbsent(s, k -> new HashMap<>()).computeIfAbsent(type, k -> create.get());
    }
    /** Whether any listener for this screen could exist (avoids creating events on every input). */
    private static boolean has(Screen s) { return s != null && EVENTS.containsKey(s); }

    public static void beforeInit(Screen s, int w, int h) {
        EVENTS.remove(s); // Fabric: listeners registered for a screen last until it is initialised again
        ScreenEvents.BEFORE_INIT.invoker().beforeInit(Minecraft.getInstance(), s, w, h);
    }
    public static void afterInit(Screen s, int w, int h) { ScreenEvents.AFTER_INIT.invoker().afterInit(Minecraft.getInstance(), s, w, h); }
    public static void remove(Screen s) { if (has(s)) ScreenEvents.remove(s).invoker().onRemove(s); }
    public static void beforeTick(Screen s) { if (has(s)) ScreenEvents.beforeTick(s).invoker().beforeTick(s); }
    public static void afterTick(Screen s) { if (has(s)) ScreenEvents.afterTick(s).invoker().afterTick(s); }
    public static void beforeExtract(Screen s, GuiGraphicsExtractor g, int x, int y, float d) { if (has(s)) ScreenEvents.beforeExtract(s).invoker().beforeExtract(s, g, x, y, d); }
    public static void afterBackground(Screen s, GuiGraphicsExtractor g, int x, int y, float d) { if (has(s)) ScreenEvents.afterBackground(s).invoker().afterBackground(s, g, x, y, d); }
    public static void afterForeground(Screen s, GuiGraphicsExtractor g, int x, int y, float d) { if (has(s)) ScreenEvents.afterForeground(s).invoker().afterForeground(s, g, x, y, d); }
    public static void afterExtract(Screen s, GuiGraphicsExtractor g, int x, int y, float d) { if (has(s)) ScreenEvents.afterExtract(s).invoker().afterExtract(s, g, x, y, d); }

    // input: returns what the vanilla call returns; a listener that disallows the input makes it count as handled
    public static boolean mouseClicked(Screen s, MouseButtonEvent e, boolean dbl) {
        if (!has(s)) return s.mouseClicked(e, dbl);
        if (!ScreenMouseEvents.allowMouseClick(s).invoker().allowMouseClick(s, e)) return true;
        ScreenMouseEvents.beforeMouseClick(s).invoker().beforeMouseClick(s, e);
        boolean r = s.mouseClicked(e, dbl);
        return ScreenMouseEvents.afterMouseClick(s).invoker().afterMouseClick(s, e, r);
    }
    public static boolean mouseReleased(Screen s, MouseButtonEvent e) {
        if (!has(s)) return s.mouseReleased(e);
        if (!ScreenMouseEvents.allowMouseRelease(s).invoker().allowMouseRelease(s, e)) return true;
        ScreenMouseEvents.beforeMouseRelease(s).invoker().beforeMouseRelease(s, e);
        boolean r = s.mouseReleased(e);
        return ScreenMouseEvents.afterMouseRelease(s).invoker().afterMouseRelease(s, e, r);
    }
    public static boolean mouseDragged(Screen s, MouseButtonEvent e, double dx, double dy) {
        if (!has(s)) return s.mouseDragged(e, dx, dy);
        if (!ScreenMouseEvents.allowMouseDrag(s).invoker().allowMouseDrag(s, e, dx, dy)) return true;
        ScreenMouseEvents.beforeMouseDrag(s).invoker().beforeMouseDrag(s, e, dx, dy);
        boolean r = s.mouseDragged(e, dx, dy);
        return ScreenMouseEvents.afterMouseDrag(s).invoker().afterMouseDrag(s, e, dx, dy, r);
    }
    public static boolean mouseScrolled(Screen s, double x, double y, double h, double v) {
        if (!has(s)) return s.mouseScrolled(x, y, h, v);
        if (!ScreenMouseEvents.allowMouseScroll(s).invoker().allowMouseScroll(s, x, y, h, v)) return true;
        ScreenMouseEvents.beforeMouseScroll(s).invoker().beforeMouseScroll(s, x, y, h, v);
        boolean r = s.mouseScrolled(x, y, h, v);
        return ScreenMouseEvents.afterMouseScroll(s).invoker().afterMouseScroll(s, x, y, h, v, r);
    }
    public static boolean keyPressed(Screen s, KeyEvent e) {
        if (!has(s)) return s.keyPressed(e);
        if (!ScreenKeyboardEvents.allowKeyPress(s).invoker().allowKeyPress(s, e)) return true;
        ScreenKeyboardEvents.beforeKeyPress(s).invoker().beforeKeyPress(s, e);
        boolean r = s.keyPressed(e);
        ScreenKeyboardEvents.afterKeyPress(s).invoker().afterKeyPress(s, e);
        return r;
    }
    public static boolean keyReleased(Screen s, KeyEvent e) {
        if (!has(s)) return s.keyReleased(e);
        if (!ScreenKeyboardEvents.allowKeyRelease(s).invoker().allowKeyRelease(s, e)) return true;
        ScreenKeyboardEvents.beforeKeyRelease(s).invoker().beforeKeyRelease(s, e);
        boolean r = s.keyReleased(e);
        ScreenKeyboardEvents.afterKeyRelease(s).invoker().afterKeyRelease(s, e);
        return r;
    }
    public static boolean charTyped(Screen s, CharacterEvent e) {
        if (!has(s)) return s.charTyped(e);
        if (!ScreenKeyboardEvents.allowCharType(s).invoker().allowCharType(s, e)) return true;
        ScreenKeyboardEvents.beforeCharType(s).invoker().beforeCharType(s, e);
        boolean r = s.charTyped(e);
        ScreenKeyboardEvents.afterCharType(s).invoker().afterCharType(s, e);
        return r;
    }
}
