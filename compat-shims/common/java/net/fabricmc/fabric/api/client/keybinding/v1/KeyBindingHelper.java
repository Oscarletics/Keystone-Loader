package net.fabricmc.fabric.api.client.keybinding.v1;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** Adds key mappings to the Controls screen. */
public final class KeyBindingHelper {
    private KeyBindingHelper() {}
    public static KeyMapping registerKeyBinding(KeyMapping keyBinding) { dev.keystone.compat.GameHooks.addKeyMapping(keyBinding); return keyBinding; }
    public static InputConstants.Key getBoundKeyOf(KeyMapping keyBinding) { return dev.keystone.compat.GameHooks.boundKey(keyBinding); }
}
