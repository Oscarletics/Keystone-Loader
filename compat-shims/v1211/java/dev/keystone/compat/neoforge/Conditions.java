package dev.keystone.compat.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.*;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** NeoForge load conditions ("neoforge:conditions") for data files read through SimpleJsonResourceReloadListener. */
public final class Conditions {
    private Conditions() {}
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("Keystone");

    public static boolean all(List<ICondition> cs) { for (ICondition c : cs) if (!c.test(ICondition.IContext.EMPTY)) return false; return true; }

    /** True when {@code json} has no neoforge:conditions or all of them pass; unreadable conditions count as failed. */
    public static boolean keep(String what, JsonElement json) {
        if (!(json instanceof JsonObject o) || !o.has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) return true;
        var r = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, o.get(ConditionalOps.DEFAULT_CONDITIONS_KEY));
        if (r.error().isPresent()) { LOG.warn("Skipping {}: unreadable neoforge:conditions: {}", what, r.error().get().message()); return false; }
        return all(r.result().get());
    }

    /** Drops entries whose conditions fail (NeoForge skips them silently); called after each data directory scan. */
    public static void filter(String dir, Map<ResourceLocation, JsonElement> map) {
        int dropped = 0;
        for (Iterator<Map.Entry<ResourceLocation, JsonElement>> it = map.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ResourceLocation, JsonElement> e = it.next();
            if (!(e.getValue() instanceof JsonObject o) || !o.has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) continue;
            var r = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, o.get(ConditionalOps.DEFAULT_CONDITIONS_KEY));
            boolean keep;
            if (r.error().isPresent()) { keep = false; LOG.warn("Skipping {} {}: unreadable neoforge:conditions: {}", dir, e.getKey(), r.error().get().message()); }
            else keep = all(r.result().get());
            if (!keep) { it.remove(); dropped++; }
        }
        if (dropped > 0) LOG.info("Skipped {} {} entr(ies) whose neoforge:conditions are not met", dropped, dir);
    }

    private static boolean registered;
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void registerBuiltins() {
        if (registered) return; registered = true;
        Registry<MapCodec<?>> r = NeoForgeRegistries.CONDITION_SERIALIZERS;
        Object[][] b = {{"mod_loaded", ModLoadedCondition.CODEC}, {"not", NotCondition.CODEC}, {"and", AndCondition.CODEC}, {"or", OrCondition.CODEC},
            {"true", TrueCondition.CODEC}, {"false", FalseCondition.CODEC}, {"item_exists", ItemExistsCondition.CODEC}, {"tag_empty", TagEmptyCondition.CODEC}}; // not26x
            //26x {"always", AlwaysCondition.CODEC}, {"never", NeverCondition.CODEC}, {"registered", RegisteredCondition.CODEC}, {"tag_empty", TagEmptyCondition.CODEC}};
        for (Object[] x : b) Registry.register((Registry) r, ResourceLocation.fromNamespaceAndPath("neoforge", (String) x[0]), x[1]);
    }
}
