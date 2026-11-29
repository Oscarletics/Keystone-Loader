package net.fabricmc.fabric.api.client.screen.v1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.gui.screens.Screen;

/** Fabric screen events (Keystone implementation; per-screen events are reset when the screen is initialised). */
public final class ScreenEvents {
    private ScreenEvents() {}
    @FunctionalInterface public interface BeforeInit { void beforeInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight); }
    public static final Event<BeforeInit> BEFORE_INIT = EventFactory.createArrayBacked(BeforeInit.class, ls -> (client, screen, scaledWidth, scaledHeight) -> { for (BeforeInit l : ls) l.beforeInit(client, screen, scaledWidth, scaledHeight); });
    @FunctionalInterface public interface AfterInit { void afterInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight); }
    public static final Event<AfterInit> AFTER_INIT = EventFactory.createArrayBacked(AfterInit.class, ls -> (client, screen, scaledWidth, scaledHeight) -> { for (AfterInit l : ls) l.afterInit(client, screen, scaledWidth, scaledHeight); });
    @FunctionalInterface public interface Remove { void onRemove(Screen screen); }
    public static Event<Remove> remove(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, Remove.class, () -> EventFactory.createArrayBacked(Remove.class, ls -> (screen) -> { for (Remove l : ls) l.onRemove(screen); })); }
    @FunctionalInterface public interface BeforeExtract { void beforeExtract(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta); }
    public static Event<BeforeExtract> beforeExtract(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, BeforeExtract.class, () -> EventFactory.createArrayBacked(BeforeExtract.class, ls -> (screen, graphics, mouseX, mouseY, tickDelta) -> { for (BeforeExtract l : ls) l.beforeExtract(screen, graphics, mouseX, mouseY, tickDelta); })); }
    @FunctionalInterface public interface AfterBackground { void afterBackground(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta); }
    public static Event<AfterBackground> afterBackground(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterBackground.class, () -> EventFactory.createArrayBacked(AfterBackground.class, ls -> (screen, graphics, mouseX, mouseY, tickDelta) -> { for (AfterBackground l : ls) l.afterBackground(screen, graphics, mouseX, mouseY, tickDelta); })); }
    @FunctionalInterface public interface AfterForeground { void afterForeground(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta); }
    public static Event<AfterForeground> afterForeground(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterForeground.class, () -> EventFactory.createArrayBacked(AfterForeground.class, ls -> (screen, graphics, mouseX, mouseY, tickDelta) -> { for (AfterForeground l : ls) l.afterForeground(screen, graphics, mouseX, mouseY, tickDelta); })); }
    @FunctionalInterface public interface AfterExtract { void afterExtract(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta); }
    public static Event<AfterExtract> afterExtract(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterExtract.class, () -> EventFactory.createArrayBacked(AfterExtract.class, ls -> (screen, graphics, mouseX, mouseY, tickDelta) -> { for (AfterExtract l : ls) l.afterExtract(screen, graphics, mouseX, mouseY, tickDelta); })); }
    @FunctionalInterface public interface BeforeTick { void beforeTick(Screen screen); }
    public static Event<BeforeTick> beforeTick(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, BeforeTick.class, () -> EventFactory.createArrayBacked(BeforeTick.class, ls -> (screen) -> { for (BeforeTick l : ls) l.beforeTick(screen); })); }
    @FunctionalInterface public interface AfterTick { void afterTick(Screen screen); }
    public static Event<AfterTick> afterTick(Screen forScreen) { return dev.keystone.compat.fabric.ScreenHooks.event(forScreen, AfterTick.class, () -> EventFactory.createArrayBacked(AfterTick.class, ls -> (screen) -> { for (AfterTick l : ls) l.afterTick(screen); })); }
}
