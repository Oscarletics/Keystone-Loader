package dev.keystone.compat.mixin;

import dev.keystone.loader.KeystoneLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Applies 26.3-only (or 26.2-only) mixins only when the running game version has the target.
 * The adapter is always compiled against 26.3.
 */
public final class McVersionMixinPlugin implements IMixinConfigPlugin {
    public static boolean atLeast(int major, int minor, int patch) {
        String v = KeystoneLoader.gameVersion();
        if (v == null || v.isEmpty()) return true; // compile-time / unset: keep 26.3 behaviour
        String[] bits = v.split("\\.");
        int maj = bits.length > 0 ? parse(bits[0]) : 0;
        int min = bits.length > 1 ? parse(bits[1]) : 0;
        int pat = bits.length > 2 ? parse(bits[2]) : 0;
        if (maj != major) return maj > major;
        if (min != minor) return min > minor;
        return pat >= patch;
    }

    private static int parse(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // net.minecraft.client.gui.Hud exists from 26.2; applying this mixin on 26.1.x fails in PREPARE.
        if (mixinClassName.endsWith(".HudMixin")) return atLeast(26, 2, 0);
        // Ingredient.getSingleItem() exists only on 26.3. The inject also has require=0 as a belt-and-braces.
        if (mixinClassName.endsWith(".IngredientExtSingleMixin")) return atLeast(26, 3, 0);
        return true;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
