package dev.keystone.compat.neoforge;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.io.Reader;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.loot.*;

/**
 * NeoForge global loot modifiers. JSON is read on each data reload (global_loot_modifiers.json per namespace, honouring
 * "replace"), decoded on first use with the server's registries, and applied after a table is rolled.
 */
public final class GlobalLoot {
    private GlobalLoot() {}
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("Keystone");
    private static final Gson GSON = new Gson();
    private static volatile Map<ResourceLocation, JsonElement> raw = Map.of();
    private static volatile List<IGlobalLootModifier> decoded;
    private static final ThreadLocal<ResourceLocation> CURRENT = new ThreadLocal<>();
    private static ReloadableServerRegistries.Holder idsFor;
    private static Map<LootTable, ResourceLocation> ids = new IdentityHashMap<>();

    public static ResourceLocation currentTable() { ResourceLocation r = CURRENT.get(); return r == null ? LootTableIdCondition.UNKNOWN_LOOT_TABLE : r; } // not26x
    //26x public static ResourceLocation currentTable() { ResourceLocation r = CURRENT.get(); return r == null ? ResourceLocation.fromNamespaceAndPath("neoforge", "unknown_loot_table") : r; }

    /** Number of global loot modifier definitions read at the last data reload. */
    public static int definitions() { return raw.size(); }

    /** Every loot_modifiers/*.json, on whichever listResources overload this game has. */
    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, JsonElement> readModifierFiles(ResourceManager rm) {
        Map<ResourceLocation, Resource> listed;
        java.util.function.Predicate<ResourceLocation> json = f -> f.getPath().endsWith(".json");
        try {
            java.lang.reflect.Method direct = ResourceManager.class.getMethod("listResources", String.class, java.util.function.Predicate.class);
            listed = (Map<ResourceLocation, Resource>) direct.invoke(rm, "loot_modifiers", json);
        } catch (NoSuchMethodException ignored) {
            listed = listResourcesBySelector(rm, json);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        Map<ResourceLocation, JsonElement> all = new TreeMap<>();
        listed.forEach((f, r) -> {
            try (Reader in = r.openAsReader()) {
                all.put(f.withPath(x -> x.substring(15, x.length() - 5)), GsonHelper.parse(in));
            } catch (Exception e) { LOG.error("Could not read global loot modifier {}: {}", f, e.toString()); }
        });
        return all;
    }

    @SuppressWarnings("unchecked")
    private static Map<ResourceLocation, Resource> listResourcesBySelector(ResourceManager rm, java.util.function.Predicate<ResourceLocation> json) {
        try {
            Class<?> selector = Class.forName("net.minecraft.server.packs.resources.ResourceManager$Selector");
            Object sel = java.lang.reflect.Proxy.newProxyInstance(selector.getClassLoader(), new Class<?>[]{selector}, (proxy, method, args) -> {
                if ("isIncluded".equals(method.getName()) && args != null && args.length == 1) return json.test((ResourceLocation) args[0]);
                if (method.getDeclaringClass() == Object.class) {
                    if ("equals".equals(method.getName())) return proxy == args[0];
                    if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                    return "loot-modifier-json";
                }
                return false;
            });
            java.lang.reflect.Method m = ResourceManager.class.getMethod("listResources", String.class, selector);
            return (Map<ResourceLocation, Resource>) m.invoke(rm, "loot_modifiers", sel);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** Data reload listener; Keystone adds it next to mods' listeners. */
    public static final PreparableReloadListener LISTENER = new SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>>() {
        @Override protected Map<ResourceLocation, JsonElement> prepare(ResourceManager rm, ProfilerFiller p) {
            // NeoForge 26.x loads every loot_modifiers/*.json (no global_loot_modifiers.json list) and sorts them by priority.
            // listResources takes a Predicate through 26.2 and ResourceManager.Selector from 26.3, so the call stays reflective.
            //26x if (true) return readModifierFiles(rm);
            LinkedHashSet<ResourceLocation> order = new LinkedHashSet<>();
            for (String ns : rm.getNamespaces()) {
                for (Resource r : rm.getResourceStack(ResourceLocation.fromNamespaceAndPath(ns, "loot_modifiers/global_loot_modifiers.json"))) {
                    try (Reader in = r.openAsReader()) {
                        JsonObject o = GsonHelper.parse(in);
                        if (GsonHelper.getAsBoolean(o, "replace", false)) order.clear();
                        for (JsonElement e : GsonHelper.getAsJsonArray(o, "entries")) { ResourceLocation id = ResourceLocation.parse(e.getAsString()); order.remove(id); order.add(id); }
                    } catch (Exception e) { LOG.error("Could not read global loot modifier list in {}: {}", r.sourcePackId(), e.toString()); }
                }
            }
            Map<ResourceLocation, JsonElement> out = new LinkedHashMap<>();
            for (ResourceLocation id : order) {
                Optional<Resource> r = rm.getResource(id.withPath(p2 -> "loot_modifiers/" + p2 + ".json"));
                if (r.isEmpty()) { LOG.warn("Global loot modifier {} is listed but has no file", id); continue; }
                try (Reader in = r.get().openAsReader()) { out.put(id, GsonHelper.parse(in)); }
                catch (Exception e) { LOG.error("Could not read global loot modifier {}: {}", id, e.toString()); }
            }
            return out;
        }
        @Override protected void apply(Map<ResourceLocation, JsonElement> m, ResourceManager rm, ProfilerFiller p) {
            raw = m; decoded = null; synchronized (GlobalLoot.class) { idsFor = null; }
            LOG.info("Loaded {} global loot modifier definition(s)", m.size());
        }
    };

    private static List<IGlobalLootModifier> modifiers(LootContext ctx) {
        List<IGlobalLootModifier> d = decoded;
        if (d != null) return d;
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, ctx.getLevel().registryAccess());
        List<IGlobalLootModifier> out = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> e : raw.entrySet()) {
            JsonElement j = e.getValue();
            if (j instanceof JsonObject o && o.has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) {
                var cs = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, o.get(ConditionalOps.DEFAULT_CONDITIONS_KEY));
                if (cs.result().isEmpty() || !Conditions.all(cs.result().get())) continue;
            }
            IGlobalLootModifier.DIRECT_CODEC.parse(ops, j).resultOrPartial(err -> LOG.error("Could not decode global loot modifier {}: {}", e.getKey(), err)).ifPresent(out::add);
        }
        //26x out.sort(Comparator.comparingInt(IGlobalLootModifier::priority));
        LOG.info("Global loot modifiers active: {}", out.size());
        decoded = out;
        return out;
    }

    private static synchronized ResourceLocation idOf(LootTable t, LootContext ctx) {
        ReloadableServerRegistries.Holder h = ctx.getLevel().getServer().reloadableRegistries();
        if (h != idsFor) {
            Map<LootTable, ResourceLocation> m = new IdentityHashMap<>();
            Registry<LootTable> reg = h.get().registryOrThrow(Registries.LOOT_TABLE); // not26x
            for (var e : reg.entrySet()) m.put(e.getValue(), e.getKey().location()); // not26x
            //26x h.lookup().lookupOrThrow(Registries.LOOT_TABLE).listElements().forEach(r -> m.put(r.value(), r.key().identifier()));
            ids = m; idsFor = h;
        }
        return ids.get(t);
    }

    /** Called after a table is rolled (LootTableMixin). */
    public static ObjectArrayList<ItemStack> apply(LootTable table, ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (raw.isEmpty() || table == LootTable.EMPTY) return loot;
        ResourceLocation prev = CURRENT.get();
        try {
            CURRENT.set(idOf(table, ctx));
            for (IGlobalLootModifier m : modifiers(ctx)) {
                try { loot = m.apply(loot, ctx); }
                catch (RuntimeException e) { LOG.error("Global loot modifier {} failed: {}", m.getClass().getName(), e.toString()); }
            }
            return loot;
        } finally { CURRENT.set(prev); }
    }

    private static boolean registered;
    /** Registers NeoForge's loot condition types and global loot modifier serializers. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void registerBuiltins() {
        if (registered) return; registered = true;
        Registry.register(net.minecraft.core.registries.BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("neoforge", "can_item_perform_ability"), CanItemPerformAbility.LOOT_CONDITION_TYPE); // not26x
        Registry.register(net.minecraft.core.registries.BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("neoforge", "loot_table_id"), LootTableIdCondition.LOOT_TABLE_ID); // not26x
        //26x Registry.register((Registry) net.minecraft.core.registries.BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("neoforge", "can_item_perform_ability"), CanItemPerformAbility.CODEC);
        //26x Registry.register((Registry) net.minecraft.core.registries.BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath("neoforge", "loot_table_id"), LootTableIdCondition.CODEC);
        Registry.register((Registry) net.neoforged.neoforge.registries.NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ResourceLocation.fromNamespaceAndPath("neoforge", "add_table"), AddTableLootModifier.CODEC);
    }
}
