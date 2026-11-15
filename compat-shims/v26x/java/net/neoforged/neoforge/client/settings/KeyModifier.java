package net.neoforged.neoforge.client.settings;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Modifier key a mapping needs held (Keystone 26.x: active state and names; no modifier rebinding UI yet). */
public enum KeyModifier {
    CONTROL { public boolean isActive(IKeyConflictContext c) { return Minecraft.getInstance().hasControlDown(); }
        public InputConstants.Key[] codes() { return keys(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL); } },
    CONTROL_OR_COMMAND { public boolean isActive(IKeyConflictContext c) { return Minecraft.getInstance().hasControlDown(); }
        public InputConstants.Key[] codes() { return osx() ? keys(GLFW_KEY_LEFT_SUPER, GLFW_KEY_RIGHT_SUPER) : keys(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL); } },
    SHIFT { public boolean isActive(IKeyConflictContext c) { return Minecraft.getInstance().hasShiftDown(); }
        public InputConstants.Key[] codes() { return keys(InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT); } },
    ALT { public boolean isActive(IKeyConflictContext c) { return Minecraft.getInstance().hasAltDown(); }
        public InputConstants.Key[] codes() { return keys(InputConstants.KEY_LALT, InputConstants.KEY_RALT); } },
    NONE { public boolean isActive(IKeyConflictContext c) { return true; }
        public InputConstants.Key[] codes() { return new InputConstants.Key[0]; } };

    private static final int GLFW_KEY_LEFT_SUPER = 343, GLFW_KEY_RIGHT_SUPER = 347;
    public static final KeyModifier[] MODIFIER_VALUES = {SHIFT, CONTROL, CONTROL_OR_COMMAND, ALT};

    private static boolean osx() { return net.minecraft.util.Util.getPlatform() == net.minecraft.util.Util.OS.OSX; }
    private static InputConstants.Key[] keys(int... codes) {
        InputConstants.Key[] r = new InputConstants.Key[codes.length];
        for (int i = 0; i < codes.length; i++) r[i] = InputConstants.Type.KEYBOARD.getOrCreate(codes[i]);
        return r;
    }

    public abstract boolean isActive(IKeyConflictContext c);
    public abstract InputConstants.Key[] codes();
    public boolean matches(InputConstants.Key k) { for (InputConstants.Key c : codes()) if (c.equals(k)) return true; return false; }

    /** NeoForge's display name of a binding with this modifier, e.g. "Ctrl + R". */
    public Component getCombinedName(InputConstants.Key key, Supplier<Component> defaultLogic) {
        return switch (this) {
            case NONE -> defaultLogic.get();
            case CONTROL -> Component.translatableWithFallback("neoforge.controlsgui.control", "Ctrl + %s", defaultLogic.get());
            case CONTROL_OR_COMMAND -> Component.translatableWithFallback(osx() ? "neoforge.controlsgui.control.mac" : "neoforge.controlsgui.control", (osx() ? "Cmd + " : "Ctrl + ") + "%s", defaultLogic.get());
            case SHIFT -> Component.translatableWithFallback("neoforge.controlsgui.shift", "Shift + %s", defaultLogic.get());
            case ALT -> Component.translatableWithFallback("neoforge.controlsgui.alt", "Alt + %s", defaultLogic.get());
        };
    }

    public static List<KeyModifier> getActiveModifiers() {
        List<KeyModifier> r = new ArrayList<>();
        for (KeyModifier m : MODIFIER_VALUES) if (m.isActive(null)) r.add(m);
        return r;
    }
    public static KeyModifier getKeyModifier(InputConstants.Key k) { for (KeyModifier m : MODIFIER_VALUES) if (m.matches(k)) return m; return NONE; }
    public static boolean isKeyCodeModifier(InputConstants.Key k) { return getKeyModifier(k) != NONE; }
    public static KeyModifier valueFromString(String s) { try { return valueOf(s); } catch (IllegalArgumentException e) { return NONE; } }
}
