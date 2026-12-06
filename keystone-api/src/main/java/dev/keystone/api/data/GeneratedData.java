package dev.keystone.api.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.worldgen.BiomeModification;
import dev.keystone.api.worldgen.FeatureEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything mods registered through the data and worldgen APIs. The loader reads it to write the generated data
 * pack ({@code keystone/generated}) and adapters read the biome modifications; mods use {@link Recipes},
 * {@link Tags}, {@link LootTables}, {@link Advancements}, {@link DataFiles} and {@code dev.keystone.api.worldgen}.
 */
public final class GeneratedData {
    private GeneratedData() {}

    /** A loot table injection. */
    public static final class Injection {
        private final Identifier table; private final LootPool pool;
        Injection(Identifier table, LootPool pool) { this.table = table; this.pool = pool; }
        /** @return target table */ public Identifier table() { return table; }
        /** @return added pool */ public LootPool pool() { return pool; }
    }

    private static final Map<Identifier, RecipeDefinition> RECIPES = new LinkedHashMap<Identifier, RecipeDefinition>();
    private static final List<Tags.Entry> TAGS = new ArrayList<Tags.Entry>();
    private static final Map<Identifier, LootTableDefinition> LOOT = new LinkedHashMap<Identifier, LootTableDefinition>();
    private static final List<Injection> INJECTIONS = new ArrayList<Injection>();
    private static final Map<Identifier, AdvancementDefinition> ADVANCEMENTS = new LinkedHashMap<Identifier, AdvancementDefinition>();
    private static final Map<String, String> RAW = new LinkedHashMap<String, String>();
    private static final Map<Identifier, FeatureEntry> FEATURES = new LinkedHashMap<Identifier, FeatureEntry>();
    private static final List<BiomeModification> BIOMES = new ArrayList<BiomeModification>();
    private static volatile int version;

    static synchronized RecipeDefinition addRecipe(RecipeDefinition r) {
        if (RECIPES.containsKey(r.id())) throw new IllegalArgumentException("Duplicate recipe " + r.id());
        RECIPES.put(r.id(), r); version++; return r;
    }
    static synchronized void addTag(Tags.Entry e) { TAGS.add(e); version++; }
    static synchronized void addLootTable(Identifier id, LootTableDefinition t) {
        if (LOOT.containsKey(id)) throw new IllegalArgumentException("Duplicate loot table " + id);
        LOOT.put(id, t); version++;
    }
    static synchronized void addLootInjection(Identifier table, LootPool pool) { INJECTIONS.add(new Injection(table, pool)); version++; }
    static synchronized void addAdvancement(Identifier id, AdvancementDefinition a) {
        if (ADVANCEMENTS.containsKey(id)) throw new IllegalArgumentException("Duplicate advancement " + id);
        ADVANCEMENTS.put(id, a); version++;
    }
    static synchronized void addRaw(String path, String json) { RAW.put(path, json); version++; }

    /** @param f a feature (from {@code Worldgen}) */
    public static synchronized void addFeature(FeatureEntry f) {
        if (FEATURES.containsKey(f.id())) throw new IllegalArgumentException("Duplicate feature " + f.id());
        FEATURES.put(f.id(), f); version++;
    }
    /** @param m a biome modification (from {@code BiomeModifications}) */
    public static synchronized void addBiomeModification(BiomeModification m) { BIOMES.add(m); version++; }

    /** @return registered recipes */ public static synchronized List<RecipeDefinition> recipes() { return Collections.unmodifiableList(new ArrayList<RecipeDefinition>(RECIPES.values())); }
    /** @return tag additions */ public static synchronized List<Tags.Entry> tags() { return Collections.unmodifiableList(new ArrayList<Tags.Entry>(TAGS)); }
    /** @return loot tables */ public static synchronized Map<Identifier, LootTableDefinition> lootTables() { return Collections.unmodifiableMap(new LinkedHashMap<Identifier, LootTableDefinition>(LOOT)); }
    /** @return loot injections */ public static synchronized List<Injection> lootInjections() { return Collections.unmodifiableList(new ArrayList<Injection>(INJECTIONS)); }
    /** @return advancements */ public static synchronized Map<Identifier, AdvancementDefinition> advancements() { return Collections.unmodifiableMap(new LinkedHashMap<Identifier, AdvancementDefinition>(ADVANCEMENTS)); }
    /** @return raw files by pack path */ public static synchronized Map<String, String> rawFiles() { return Collections.unmodifiableMap(new LinkedHashMap<String, String>(RAW)); }
    /** @return worldgen features */ public static synchronized List<FeatureEntry> features() { return Collections.unmodifiableList(new ArrayList<FeatureEntry>(FEATURES.values())); }
    /** @return biome modifications */ public static synchronized List<BiomeModification> biomeModifications() { return Collections.unmodifiableList(new ArrayList<BiomeModification>(BIOMES)); }
    /** @return a counter that changes whenever anything is added */ public static int version() { return version; }

    /**
     * Normalises a block or item id ({@code stone} becomes {@code minecraft:stone}).
     * @param id the id
     * @return the full id
     */
    public static String itemId(String id) { return Recipes.checkItem(id); }

    /** Clears everything (tests only). */
    public static synchronized void resetForTests() {
        RECIPES.clear(); TAGS.clear(); LOOT.clear(); INJECTIONS.clear(); ADVANCEMENTS.clear(); RAW.clear(); FEATURES.clear(); BIOMES.clear(); version++;
    }
}
