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
    /** NeoForge's display name of a binding with this modifier, e.g. "Ctrl + R". */
    public net.minecraft.network.chat.Component getCombinedName(InputConstants.Key key, java.util.function.Supplier<net.minecraft.network.chat.Component> defaultLogic) {
        return switch (this) {
            case NONE -> defaultLogic.get();
            case CONTROL -> net.minecraft.network.chat.Component.translatableWithFallback(net.minecraft.client.Minecraft.ON_OSX ? "neoforge.controlsgui.control.mac" : "neoforge.controlsgui.control", (net.minecraft.client.Minecraft.ON_OSX ? "Cmd + " : "Ctrl + ") + "%s", defaultLogic.get());
            case SHIFT -> net.minecraft.network.chat.Component.translatableWithFallback("neoforge.controlsgui.shift", "Shift + %s", defaultLogic.get());
            case ALT -> net.minecraft.network.chat.Component.translatableWithFallback("neoforge.controlsgui.alt", "Alt + %s", defaultLogic.get());
        };
    }
    public abstract boolean matches(InputConstants.Key k);
    public static KeyModifier getActiveModifier() { for (KeyModifier m : values()) if (m != NONE && m.isActive(null)) return m; return NONE; }
    public static boolean isKeyCodeModifier(InputConstants.Key k) { for (KeyModifier m : values()) if (m.matches(k)) return true; return false; }
    public static KeyModifier valueFromString(String s) { try { return valueOf(s); } catch (IllegalArgumentException e) { return NONE; } }
}
