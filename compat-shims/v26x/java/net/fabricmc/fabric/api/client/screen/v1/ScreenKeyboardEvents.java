package net.fabricmc.fabric.api.client.screen.v1;

import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.gui.screens.Screen;

/** Fabric screen events (Keystone implementation; per-screen events are reset when the screen is initialised). */
public final class ScreenKeyboardEvents {
    private ScreenKeyboardEvents() {}
    @FunctionalInterface public interface AllowKeyPress { boolean allowKeyPress(Screen screen, KeyEvent context); }
    public static Event<AllowKeyPress> allowKeyPress(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AllowKeyPress.class, () -> EventFactory.createArrayBacked(AllowKeyPress.class, ls -> (screen, context) -> { for (AllowKeyPress l : ls) if (!l.allowKeyPress(screen, context)) return false; return true; })); }
    @FunctionalInterface public interface AllowKeyRelease { boolean allowKeyRelease(Screen screen, KeyEvent context); }
    public static Event<AllowKeyRelease> allowKeyRelease(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AllowKeyRelease.class, () -> EventFactory.createArrayBacked(AllowKeyRelease.class, ls -> (screen, context) -> { for (AllowKeyRelease l : ls) if (!l.allowKeyRelease(screen, context)) return false; return true; })); }
    @FunctionalInterface public interface AllowCharType { boolean allowCharType(Screen screen, CharacterEvent context); }
    public static Event<AllowCharType> allowCharType(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AllowCharType.class, () -> EventFactory.createArrayBacked(AllowCharType.class, ls -> (screen, context) -> { for (AllowCharType l : ls) if (!l.allowCharType(screen, context)) return false; return true; })); }
    @FunctionalInterface public interface BeforeKeyPress { void beforeKeyPress(Screen screen, KeyEvent context); }
    public static Event<BeforeKeyPress> beforeKeyPress(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, BeforeKeyPress.class, () -> EventFactory.createArrayBacked(BeforeKeyPress.class, ls -> (screen, context) -> { for (BeforeKeyPress l : ls) l.beforeKeyPress(screen, context); })); }
    @FunctionalInterface public interface BeforeKeyRelease { void beforeKeyRelease(Screen screen, KeyEvent context); }
    public static Event<BeforeKeyRelease> beforeKeyRelease(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, BeforeKeyRelease.class, () -> EventFactory.createArrayBacked(BeforeKeyRelease.class, ls -> (screen, context) -> { for (BeforeKeyRelease l : ls) l.beforeKeyRelease(screen, context); })); }
    @FunctionalInterface public interface BeforeCharType { void beforeCharType(Screen screen, CharacterEvent context); }
    public static Event<BeforeCharType> beforeCharType(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, BeforeCharType.class, () -> EventFactory.createArrayBacked(BeforeCharType.class, ls -> (screen, context) -> { for (BeforeCharType l : ls) l.beforeCharType(screen, context); })); }
    @FunctionalInterface public interface AfterKeyPress { void afterKeyPress(Screen screen, KeyEvent context); }
    public static Event<AfterKeyPress> afterKeyPress(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterKeyPress.class, () -> EventFactory.createArrayBacked(AfterKeyPress.class, ls -> (screen, context) -> { for (AfterKeyPress l : ls) l.afterKeyPress(screen, context); })); }
    @FunctionalInterface public interface AfterKeyRelease { void afterKeyRelease(Screen screen, KeyEvent context); }
    public static Event<AfterKeyRelease> afterKeyRelease(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterKeyRelease.class, () -> EventFactory.createArrayBacked(AfterKeyRelease.class, ls -> (screen, context) -> { for (AfterKeyRelease l : ls) l.afterKeyRelease(screen, context); })); }
    @FunctionalInterface public interface AfterCharType { void afterCharType(Screen screen, CharacterEvent context); }
    public static Event<AfterCharType> afterCharType(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterCharType.class, () -> EventFactory.createArrayBacked(AfterCharType.class, ls -> (screen, context) -> { for (AfterCharType l : ls) l.afterCharType(screen, context); })); }
}
