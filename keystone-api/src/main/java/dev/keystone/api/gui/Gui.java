package dev.keystone.api.gui;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.text.Text;
import java.util.function.Function;

/** Registration for simple screens and HUD overlays. Container menus are registered through {@link dev.keystone.api.registry.Registries#menus()}. */
public final class Gui {
    private Gui() {}

    /**
     * Registers a factory for a simple (non-container) screen. The server opens it with
     * {@link dev.keystone.api.entity.Player#openSimpleScreen(Identifier, Text)}.
     * @param id screen id (typically {@code modid:path})
     * @param factory factory given the title
     */
    public static void registerScreen(Identifier id, Function<Text, SimpleScreen> factory) {
        KeystoneRuntime.get().registerSimpleScreen(id, factory);
    }

    /**
     * Registers a HUD overlay. It is called every client frame while a world is loaded.
     * @param overlay overlay
     */
    public static void hud(HudOverlay overlay) {
        KeystoneRuntime.get().registerHud(overlay);
    }

    /**
     * Opens a simple screen on the game client. No-op on a dedicated server.
     * @param screen screen
     */
    public static void openScreen(SimpleScreen screen) {
        KeystoneRuntime.get().openClientScreen(screen);
    }
}
