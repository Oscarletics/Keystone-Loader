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

/** Keystone's Fabric screen events: per-screen event storage and the calls the client mixins make. Also posts NeoForge ScreenEvents when that runtime is on. Render thread only. */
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
        dev.keystone.compat.ScreenHooks.initPre(s);
    }
    public static void afterInit(Screen s, int w, int h) {
        ScreenEvents.AFTER_INIT.invoker().afterInit(Minecraft.getInstance(), s, w, h);
        dev.keystone.compat.ScreenHooks.initPost(s);
    }
    public static void remove(Screen s) { if (has(s)) ScreenEvents.remove(s).invoker().onRemove(s); }
    public static void beforeTick(Screen s) { if (has(s)) ScreenEvents.beforeTick(s).invoker().beforeTick(s); }
    public static void afterTick(Screen s) { if (has(s)) ScreenEvents.afterTick(s).invoker().afterTick(s); }
    public static boolean beforeExtract(Screen s, GuiGraphicsExtractor g, int x, int y, float d) {
        if (dev.keystone.compat.ScreenHooks.renderPre(s, g, x, y, d)) return true;
        if (has(s)) ScreenEvents.beforeExtract(s).invoker().beforeExtract(s, g, x, y, d);
        return false;
    }
    public static void afterBackground(Screen s, GuiGraphicsExtractor g, int x, int y, float d) {
        if (has(s)) ScreenEvents.afterBackground(s).invoker().afterBackground(s, g, x, y, d);
        dev.keystone.compat.ScreenHooks.background(s, g, x, y, d);
    }
    public static void afterForeground(Screen s, GuiGraphicsExtractor g, int x, int y, float d) {
        if (has(s)) ScreenEvents.afterForeground(s).invoker().afterForeground(s, g, x, y, d);
        dev.keystone.compat.ScreenHooks.foreground(s, g, x, y, d);
    }
    public static void afterExtract(Screen s, GuiGraphicsExtractor g, int x, int y, float d) {
        if (has(s)) ScreenEvents.afterExtract(s).invoker().afterExtract(s, g, x, y, d);
        dev.keystone.compat.ScreenHooks.renderPost(s, g, x, y, d);
    }

    // input: returns what the vanilla call returns; a listener that disallows the input makes it count as handled
    public static boolean mouseClicked(Screen s, MouseButtonEvent e, boolean dbl) {
        if (dev.keystone.compat.ScreenHooks.mousePressedPre(s, e, dbl)) return true;
        boolean r;
        if (!has(s)) r = s.mouseClicked(e, dbl);
        else {
            if (!ScreenMouseEvents.allowMouseClick(s).invoker().allowMouseClick(s, e)) return true;
            ScreenMouseEvents.beforeMouseClick(s).invoker().beforeMouseClick(s, e);
            r = s.mouseClicked(e, dbl);
            r = ScreenMouseEvents.afterMouseClick(s).invoker().afterMouseClick(s, e, r);
        }
        return dev.keystone.compat.ScreenHooks.mousePressedPost(s, e, dbl, r);
    }
    public static boolean mouseReleased(Screen s, MouseButtonEvent e) {
        if (dev.keystone.compat.ScreenHooks.mouseReleasedPre(s, e)) return true;
        boolean r;
        if (!has(s)) r = s.mouseReleased(e);
        else {
            if (!ScreenMouseEvents.allowMouseRelease(s).invoker().allowMouseRelease(s, e)) return true;
            ScreenMouseEvents.beforeMouseRelease(s).invoker().beforeMouseRelease(s, e);
            r = s.mouseReleased(e);
            r = ScreenMouseEvents.afterMouseRelease(s).invoker().afterMouseRelease(s, e, r);
        }
        return dev.keystone.compat.ScreenHooks.mouseReleasedPost(s, e, r);
    }
    public static boolean mouseDragged(Screen s, MouseButtonEvent e, double dx, double dy) {
        if (dev.keystone.compat.ScreenHooks.mouseDraggedPre(s, e, dx, dy)) return true;
        boolean r;
        if (!has(s)) r = s.mouseDragged(e, dx, dy);
        else {
            if (!ScreenMouseEvents.allowMouseDrag(s).invoker().allowMouseDrag(s, e, dx, dy)) return true;
            ScreenMouseEvents.beforeMouseDrag(s).invoker().beforeMouseDrag(s, e, dx, dy);
            r = s.mouseDragged(e, dx, dy);
            r = ScreenMouseEvents.afterMouseDrag(s).invoker().afterMouseDrag(s, e, dx, dy, r);
        }
        dev.keystone.compat.ScreenHooks.mouseDraggedPost(s, e, dx, dy);
        return r;
    }
    public static boolean mouseScrolled(Screen s, double x, double y, double h, double v) {
        if (dev.keystone.compat.ScreenHooks.scrolledPre(s, x, y, h, v)) return true;
        boolean r;
        if (!has(s)) r = s.mouseScrolled(x, y, h, v);
        else {
            if (!ScreenMouseEvents.allowMouseScroll(s).invoker().allowMouseScroll(s, x, y, h, v)) return true;
            ScreenMouseEvents.beforeMouseScroll(s).invoker().beforeMouseScroll(s, x, y, h, v);
            r = s.mouseScrolled(x, y, h, v);
            r = ScreenMouseEvents.afterMouseScroll(s).invoker().afterMouseScroll(s, x, y, h, v, r);
        }
        dev.keystone.compat.ScreenHooks.scrolledPost(s, x, y, h, v);
        return r;
    }
    public static boolean keyPressed(Screen s, KeyEvent e) {
        if (dev.keystone.compat.ScreenHooks.keyPressedPre(s, e)) return true;
        boolean r;
        if (!has(s)) r = s.keyPressed(e);
        else {
            if (!ScreenKeyboardEvents.allowKeyPress(s).invoker().allowKeyPress(s, e)) return true;
            ScreenKeyboardEvents.beforeKeyPress(s).invoker().beforeKeyPress(s, e);
            r = s.keyPressed(e);
            ScreenKeyboardEvents.afterKeyPress(s).invoker().afterKeyPress(s, e);
        }
        if (dev.keystone.compat.ScreenHooks.keyPressedPost(s, e)) return true;
        return r;
    }
    public static boolean keyReleased(Screen s, KeyEvent e) {
        if (dev.keystone.compat.ScreenHooks.keyReleasedPre(s, e)) return true;
        boolean r;
        if (!has(s)) r = s.keyReleased(e);
        else {
            if (!ScreenKeyboardEvents.allowKeyRelease(s).invoker().allowKeyRelease(s, e)) return true;
            ScreenKeyboardEvents.beforeKeyRelease(s).invoker().beforeKeyRelease(s, e);
            r = s.keyReleased(e);
            ScreenKeyboardEvents.afterKeyRelease(s).invoker().afterKeyRelease(s, e);
        }
        if (dev.keystone.compat.ScreenHooks.keyReleasedPost(s, e)) return true;
        return r;
    }
    public static boolean charTyped(Screen s, CharacterEvent e) {
        if (dev.keystone.compat.ScreenHooks.charPre(s, e)) return true;
        boolean r;
        if (!has(s)) r = s.charTyped(e);
        else {
            if (!ScreenKeyboardEvents.allowCharType(s).invoker().allowCharType(s, e)) return true;
            ScreenKeyboardEvents.beforeCharType(s).invoker().beforeCharType(s, e);
            r = s.charTyped(e);
            ScreenKeyboardEvents.afterCharType(s).invoker().afterCharType(s, e);
        }
        dev.keystone.compat.ScreenHooks.charPost(s, e);
        return r;
    }
}
