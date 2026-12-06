package dev.keystone.api.config;

import dev.keystone.api.entity.Player;
import dev.keystone.api.spi.KeystoneRuntime;

/** Opens the in-game config screen for a registered mod config. */
public final class ConfigScreens {
    private ConfigScreens() {}

    /**
     * Opens this mod's config screen for the player (server-side; the client is sent the screen).
     * @param player the player
     * @param modId the mod id whose config should be shown
     */
    public static void open(Player player, String modId) {
        KeystoneRuntime.get().openConfigScreen(player, modId);
    }
}
