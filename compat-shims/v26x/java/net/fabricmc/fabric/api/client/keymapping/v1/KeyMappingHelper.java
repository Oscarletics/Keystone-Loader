package net.fabricmc.fabric.api.client.keymapping.v1;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** Fabric 26.x name of KeyBindingHelper: adds key mappings to the Controls screen. */
public final class KeyMappingHelper {
    private KeyMappingHelper() {}
    public static KeyMapping registerKeyMapping(KeyMapping mapping) { dev.keystone.compat.GameHooks.addKeyMapping(mapping); return mapping; }
    public static InputConstants.Key getBoundKeyOf(KeyMapping mapping) { return dev.keystone.compat.GameHooks.boundKey(mapping); }
}
