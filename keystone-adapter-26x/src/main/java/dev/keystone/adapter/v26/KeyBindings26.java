package dev.keystone.adapter.v26;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keystone.api.Identifier;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Vanilla Controls-menu key bindings on 26.x. Client-only. */
public final class KeyBindings26 {
    private KeyBindings26() {}

    record Bound(KeyMapping mapping, Runnable onPress) {}
    static final List<Bound> BOUND = new ArrayList<>();

    static void register(Identifier id, String defaultKey, String category, Runnable onPress) {
        String name = "key." + id.namespace() + "." + id.path();
        String label = (category == null || category.isBlank()) ? id.namespace() : category;
        var catId = net.minecraft.resources.Identifier.fromNamespaceAndPath(id.namespace(), slug(label));
        KeyMapping.Category cat = KeyMapping.Category.register(catId);
        InputConstants.Key key = InputConstants.getKey(vanillaKeyName(defaultKey));
        KeyMapping mapping = new KeyMapping(name, key.getType(), key.getValue(), cat);
        BOUND.add(new Bound(mapping, onPress));
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            install(mc.options);
            // Re-read options.txt so a previously saved binding is applied.
            mc.options.load();
        }
    }

    public static KeyMapping[] merge(KeyMapping[] current) {
        if (BOUND.isEmpty()) return current;
        List<KeyMapping> list = new ArrayList<>(java.util.Arrays.asList(current));
        boolean changed = false;
        for (Bound b : BOUND) {
            if (!list.contains(b.mapping)) { list.add(b.mapping); changed = true; }
        }
        return changed ? list.toArray(new KeyMapping[0]) : current;
    }

    static void install(Options options) {
        KeyMapping[] next = merge(options.keyMappings);
        if (next != options.keyMappings && options instanceof OptionsKeyAccess access) {
            access.keystone$setKeyMappings(next);
        }
    }

    public static void tick() {
        for (Bound b : BOUND) {
            while (b.mapping.consumeClick()) {
                try { b.onPress.run(); }
                catch (Throwable t) { KeystoneLoader.log("Key binding failed: " + t); }
            }
        }
    }

    static String vanillaKeyName(String raw) {
        String s = raw == null ? "key.keyboard.unknown" : raw.trim();
        if (s.startsWith("key.")) return s;
        if (s.length() == 1) return "key.keyboard." + s.toLowerCase(Locale.ROOT);
        return "key.keyboard." + s.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    static String slug(String s) {
        String out = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        out = out.replaceAll("^_+|_+$", "");
        return out.isEmpty() ? "misc" : out;
    }
}
