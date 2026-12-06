package dev.keystone.api.client;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;

/**
 * A named client key binding. The default key is a letter or vanilla-style name
 * such as {@code G} or {@code key.keyboard.g}. Fires {@code onPress} once per press
 * (not on repeat or release). The binding appears in the vanilla Controls screen,
 * can be rebound, and is saved in {@code options.txt}. Raw key events are still
 * available on {@link dev.keystone.api.event.KeyEvents#KEY}.
 */
public final class KeyBinding {
    private KeyBinding() {}
    /**
     * @param id binding id (translation key {@code key.<namespace>.<path>})
     * @param defaultKey default key name
     * @param category grouping label
     * @param onPress callback on the client render thread
     */
    public static void register(Identifier id, String defaultKey, String category, Runnable onPress) {
        KeystoneRuntime.get().registerKeyBinding(id, defaultKey, category, onPress);
    }
}
