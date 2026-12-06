package dev.keystone.adapter.v1211;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keystone.api.Identifier;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Vanilla Controls-menu key bindings. Client-only. */
public final class KeyBindings1211 {
    private KeyBindings1211() {}

    record Bound(KeyMapping mapping, Runnable onPress) {}
    static final List<Bound> BOUND = new ArrayList<>();

    static void register(Identifier id, String defaultKey, String category, Runnable onPress) {
        String name = "key." + id.namespace() + "." + id.path();
        String cat = categoryKey(id, category);
        ensureCategory(cat);
        InputConstants.Key key = InputConstants.getKey(vanillaKeyName(defaultKey));
        KeyMapping mapping = new KeyMapping(name, key.getType(), key.getValue(), cat);
        BOUND.add(new Bound(mapping, onPress));
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            install(mc.options);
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

    static String categoryKey(Identifier id, String category) {
        if (category != null && category.startsWith("key.categories.")) return category;
        return "key.categories." + id.namespace();
    }

    @SuppressWarnings("unchecked")
    static void ensureCategory(String category) {
        try {
            Field order = KeyMapping.class.getDeclaredField("CATEGORY_SORT_ORDER");
            order.setAccessible(true);
            Map<String, Integer> map = (Map<String, Integer>) order.get(null);
            if (!map.containsKey(category)) {
                int max = 0;
                for (Integer v : map.values()) if (v != null && v > max) max = v;
                map.put(category, max + 1);
            }
            try {
                Field cats = KeyMapping.class.getDeclaredField("CATEGORIES");
                cats.setAccessible(true);
                @SuppressWarnings("rawtypes")
                java.util.Set set = (java.util.Set) cats.get(null);
                set.add(category);
            } catch (ReflectiveOperationException ignored) {}
        } catch (ReflectiveOperationException e) {
            KeystoneLoader.log("WARN could not register key category " + category + ": " + e);
        }
    }

    static String vanillaKeyName(String raw) {
        String s = raw == null ? "key.keyboard.unknown" : raw.trim();
        if (s.startsWith("key.")) return s;
        return "key.keyboard." + s.toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
