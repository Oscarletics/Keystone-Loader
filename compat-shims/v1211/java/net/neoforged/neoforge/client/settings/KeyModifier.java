package net.neoforged.neoforge.client.settings;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** Modifier key a mapping needs held (Keystone: active state only, no modifier rebinding UI). */
public enum KeyModifier {
    CONTROL { public boolean isActive(IKeyConflictContext c) { return Screen.hasControlDown(); } public boolean matches(InputConstants.Key k) { int v = k.getValue(); return v == GLFW.GLFW_KEY_LEFT_CONTROL || v == GLFW.GLFW_KEY_RIGHT_CONTROL || v == GLFW.GLFW_KEY_LEFT_SUPER || v == GLFW.GLFW_KEY_RIGHT_SUPER; } },
    SHIFT { public boolean isActive(IKeyConflictContext c) { return Screen.hasShiftDown(); } public boolean matches(InputConstants.Key k) { int v = k.getValue(); return v == GLFW.GLFW_KEY_LEFT_SHIFT || v == GLFW.GLFW_KEY_RIGHT_SHIFT; } },
    ALT { public boolean isActive(IKeyConflictContext c) { return Screen.hasAltDown(); } public boolean matches(InputConstants.Key k) { int v = k.getValue(); return v == GLFW.GLFW_KEY_LEFT_ALT || v == GLFW.GLFW_KEY_RIGHT_ALT; } },
    NONE { public boolean isActive(IKeyConflictContext c) { return true; } public boolean matches(InputConstants.Key k) { return false; } };

    public abstract boolean isActive(IKeyConflictContext c);
    public abstract boolean matches(InputConstants.Key k);
    public static KeyModifier getActiveModifier() { for (KeyModifier m : values()) if (m != NONE && m.isActive(null)) return m; return NONE; }
    public static boolean isKeyCodeModifier(InputConstants.Key k) { for (KeyModifier m : values()) if (m.matches(k)) return true; return false; }
    public static KeyModifier valueFromString(String s) { try { return valueOf(s); } catch (IllegalArgumentException e) { return NONE; } }
}
