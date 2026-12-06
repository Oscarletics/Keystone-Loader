package dev.keystone.loader.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.AdvancementDefinition;
import dev.keystone.api.data.GeneratedData;
import dev.keystone.api.data.LootPool;
import dev.keystone.api.data.LootTableDefinition;
import dev.keystone.api.data.RecipeDefinition;
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.enchantment.EnchantmentTarget;
import dev.keystone.api.worldgen.FeatureEntry;
import dev.keystone.api.worldgen.OreDefinition;
import dev.keystone.api.worldgen.PatchDefinition;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static dev.keystone.loader.data.Json.arr;
import static dev.keystone.loader.data.Json.obj;

/**
 * Turns everything mods registered through the data, worldgen and enchantment APIs into data-pack files in the
 * running game's format. Adapters add the result as the always-on {@code keystone/generated} pack, above the mods'
 * own jar packs, so a mod can mix code-registered and file data.
 */
public final class DataPackWriter {
    private DataPackWriter() {}

    /** The data formats Keystone writes. */
    public enum Format {
        /** 1.20.1: plural folders, object ingredients, {@code item} results */ V1201,
        /** 1.21.1: singular folders, object ingredients, {@code id} results, data-driven enchantments */ V1211,
        /** 26.1 to 26.2: string ingredients, new advancement backgrounds */ V26_1,
        /** 26.3: {@code worldgen/feature}, flattened feature configs, new loot table conditions and modifiers */ V26_3;

        /**
         * @param gameVersion the running game version
         * @return its format
         */
        public static Format forGame(String gameVersion) {
            if (gameVersion == null) return V26_3;
            if (gameVersion.startsWith("1.20")) return V1201;
            if (gameVersion.startsWith("1.21")) return V1211;
            if (gameVersion.startsWith("26.1") || gameVersion.startsWith("26.2")) return V26_1;
            return V26_3;
        }
        boolean old() { return this == V1201 || this == V1211; }
    }

    /**
     * Builds every generated file.
     * @param f the format
     * @param enchantments Keystone enchantments to write as data (ignored on 1.20.1, which registers them in code)
     * @param existing reads an existing data file (for loot injections) by pack path such as
     *                 {@code data/minecraft/loot_table/chests/simple_dungeon.json}; null if absent
     * @return file contents by pack path
     */
    public static Map<String, String> generate(Format f, Map<Identifier, EnchantmentDefinition> enchantments, Function<String, String> existing) {
        Map<String, String> out = new LinkedHashMap<String, String>();
        Map<String, Set<String>> tags = new LinkedHashMap<String, Set<String>>();
        for (RecipeDefinition r : GeneratedData.recipes()) out.put(path(r.id(), f == Format.V1201 ? "recipes" : "recipe"), Json.write(recipe(f, r)));
        for (Map.Entry<Identifier, LootTableDefinition> e : GeneratedData.lootTables().entrySet())
            out.put(path(e.getKey(), loot(f)), Json.write(lootTable(f, e.getKey(), e.getValue())));
        Map<Identifier, List<LootPool>> inject = new LinkedHashMap<Identifier, List<LootPool>>();
        for (GeneratedData.Injection i : GeneratedData.lootInjections()) {
            List<LootPool> l = inject.get(i.table());
            if (l == null) { l = new ArrayList<LootPool>(); inject.put(i.table(), l); }
            l.add(i.pool());
        }
        for (Map.Entry<Identifier, List<LootPool>> e : inject.entrySet()) {
            String p = path(e.getKey(), loot(f));
            String base = out.containsKey(p) ? out.get(p) : existing == null ? null : existing.apply(p);
            List<Object> pools = new ArrayList<Object>();
            for (LootPool pool : e.getValue()) pools.add(pool(f, pool));
            if (base == null) {
                dev.keystone.loader.KeystoneLoader.log("Loot injection into " + e.getKey() + ": no such table found; creating it");
                out.put(p, Json.write(obj("type", "minecraft:chest", "pools", pools)));
            } else out.put(p, injectPools(base, pools));
        }
        for (Map.Entry<Identifier, AdvancementDefinition> e : GeneratedData.advancements().entrySet())
            out.put(path(e.getKey(), f == Format.V1201 ? "advancements" : "advancement"), Json.write(advancement(f, e.getValue())));
        for (FeatureEntry fe : GeneratedData.features()) feature(f, fe, out);
        if (f != Format.V1201 && enchantments != null)
            for (Map.Entry<Identifier, EnchantmentDefinition> e : enchantments.entrySet()) enchantment(f, e.getKey(), e.getValue(), out, tags);
        for (Tags.Entry t : GeneratedData.tags()) {
            String p = path(t.tag(), "tags/" + tagDir(f, t.type()));
            Set<String> s = tags.get(p);
            if (s == null) { s = new LinkedHashSet<String>(); tags.put(p, s); }
            s.addAll(t.values());
        }
        for (Map.Entry<String, Set<String>> e : tags.entrySet())
            out.put(e.getKey(), Json.write(obj("replace", false, "values", new ArrayList<Object>(e.getValue()))));
        out.putAll(GeneratedData.rawFiles());
        return out;
    }

    /**
     * Writes the generated pack to a directory, replacing what was there.
     * @param root pack root (its {@code data/} is rewritten)
     * @param files from {@link #generate}
     * @throws IOException if writing fails
     */
    public static void write(Path root, Map<String, String> files) throws IOException {
        Path data = root.resolve("data");
        if (Files.exists(data)) try (Stream<Path> s = Files.walk(data)) {
            List<Path> all = new ArrayList<Path>();
            s.forEach(all::add);
            all.sort(Comparator.reverseOrder());
            for (Path p : all) Files.deleteIfExists(p);
        }
        Files.createDirectories(root);
        Files.write(root.resolve("pack.mcmeta"), ("{\"pack\": {\"description\": \"Keystone generated data\", \"pack_format\": 15}}\n").getBytes(StandardCharsets.UTF_8));
        for (Map.Entry<String, String> e : files.entrySet()) {
            Path p = root.resolve(e.getKey());
            Files.createDirectories(p.getParent());
            Files.write(p, e.getValue().getBytes(StandardCharsets.UTF_8));
        }
    }

    static String path(Identifier id, String dir) { return "data/" + id.namespace() + "/" + dir + "/" + id.path() + ".json"; }
    static String loot(Format f) { return f == Format.V1201 ? "loot_tables" : "loot_table"; }

    static String tagDir(Format f, TagType t) {
        switch (t) {
            case BLOCK: return f == Format.V1201 ? "blocks" : "block";
            case ITEM: return f == Format.V1201 ? "items" : "item";
            case ENTITY_TYPE: return f == Format.V1201 ? "entity_types" : "entity_type";
            case BIOME: return "worldgen/biome";
            default: return "enchantment";
        }
    }

    // ---- recipes ----

    static Object ingredient(Format f, String s) {
        if (!f.old()) return s;
        return s.startsWith("#") ? obj("tag", s.substring(1)) : obj("item", s);
    }

    static Map<String, Object> recipe(Format f, RecipeDefinition r) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        switch (r.type()) {
            case SHAPED: {
                m.put("type", "minecraft:crafting_shaped");
                if (r.group() != null) m.put("group", r.group());
                Map<String, Object> key = new LinkedHashMap<String, Object>();
                for (Map.Entry<Character, String> e : r.keys().entrySet()) key.put(String.valueOf(e.getKey()), ingredient(f, e.getValue()));
                m.put("key", key);
                m.put("pattern", new ArrayList<Object>(r.pattern()));
                m.put("result", craftResult(f, r));
                return m;
            }
            case SHAPELESS: {
                m.put("type", "minecraft:crafting_shapeless");
                if (r.group() != null) m.put("group", r.group());
                List<Object> ing = new ArrayList<Object>();
                for (String s : r.ingredients()) ing.add(ingredient(f, s));
                m.put("ingredients", ing);
                m.put("result", craftResult(f, r));
                return m;
            }
            case STONECUTTING:
                m.put("type", "minecraft:stonecutting");
                m.put("ingredient", ingredient(f, r.ingredients().get(0)));
                if (f == Format.V1201) { m.put("result", r.result()); m.put("count", r.count()); }
                else m.put("result", obj("count", r.count(), "id", r.result()));
                return m;
            default:
                m.put("type", r.type() == RecipeDefinition.Type.SMELTING ? "minecraft:smelting" : r.type() == RecipeDefinition.Type.BLASTING ? "minecraft:blasting"
                        : r.type() == RecipeDefinition.Type.SMOKING ? "minecraft:smoking" : "minecraft:campfire_cooking");
                m.put("cookingtime", r.cookingTime());
                m.put("experience", r.experience());
                m.put("ingredient", ingredient(f, r.ingredients().get(0)));
                m.put("result", f == Format.V1201 ? r.result() : obj("id", r.result()));
                return m;
        }
    }

    static Object craftResult(Format f, RecipeDefinition r) {
        return f == Format.V1201 ? obj("item", r.result(), "count", r.count()) : obj("count", r.count(), "id", r.result());
    }

    // ---- loot ----

    static Map<String, Object> lootTable(Format f, Identifier id, LootTableDefinition t) {
        List<Object> pools = new ArrayList<Object>();
        for (LootPool p : t.pools()) pools.add(pool(f, p));
        String type;
        switch (t.kind()) {
            case BLOCK: type = "minecraft:block"; break;
            case ENTITY: type = "minecraft:entity"; break;
            case CHEST: type = "minecraft:chest"; break;
            default: type = "minecraft:generic";
        }
        return obj("type", type, "pools", pools, "random_sequence", id.toString());
    }

    static Map<String, Object> pool(Format f, LootPool p) {
        List<Object> conds = new ArrayList<Object>();
        if (p.isSurvivesExplosion()) conds.add(cond(f, "minecraft:survives_explosion"));
        if (p.isKilledByPlayer()) conds.add(cond(f, "minecraft:killed_by_player"));
        if (p.chance() < 1f) { Map<String, Object> c = cond(f, "minecraft:random_chance"); c.put("chance", p.chance()); conds.add(c); }
        List<Object> entries = new ArrayList<Object>();
        for (LootPool.ItemEntry e : p.entries()) {
            Map<String, Object> en = obj("type", "minecraft:item", "name", e.item());
            if (e.weight() != 1) en.put("weight", e.weight());
            if (e.min() != 1 || e.max() != 1) {
                Object count = e.min() == e.max() ? (f == Format.V26_3 ? (Object) e.min() : (Object) (float) e.min())
                        : f == Format.V26_3 ? obj("type", "minecraft:uniform", "max", e.max(), "min", e.min())
                        : obj("type", "minecraft:uniform", "max", (float) e.max(), "min", (float) e.min());
                if (f == Format.V26_3) en.put("modifier", obj("type", "minecraft:set_count", "count", count));
                else en.put("functions", arr(obj("count", count, "function", "minecraft:set_count")));
            }
            entries.add(en);
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        if (!conds.isEmpty()) {
            if (f == Format.V26_3) m.put("condition", conds.size() == 1 ? conds.get(0) : obj("type", "minecraft:all_of", "terms", conds));
            else m.put("conditions", conds);
        }
        m.put("entries", entries);
        m.put("rolls", f == Format.V26_3 ? (Object) p.rolls() : (Object) (float) p.rolls());
        return m;
    }

    static Map<String, Object> cond(Format f, String type) { return f == Format.V26_3 ? obj("type", type) : obj("condition", type); }

    /** Adds pools to the {@code "pools"} array of an existing table's JSON text. */
    static String injectPools(String base, List<Object> pools) {
        StringBuilder add = new StringBuilder();
        for (Object p : pools) add.append(Json.write(p).trim()).append(",\n");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"pools\"\\s*:\\s*\\[").matcher(base);
        if (m.find()) {
            String rest = base.substring(m.end());
            boolean empty = rest.trim().startsWith("]");
            String ins = empty ? add.substring(0, add.length() - 2) : add.toString();
            return base.substring(0, m.end()) + "\n" + ins + rest;
        }
        int brace = base.indexOf('{');
        if (brace < 0) throw new IllegalArgumentException("not a loot table");
        return base.substring(0, brace + 1) + "\"pools\": [" + add.substring(0, add.length() - 2) + "]," + base.substring(brace + 1);
    }

    // ---- advancements ----

    static Map<String, Object> advancement(Format f, AdvancementDefinition a) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        if (a.parent() != null) m.put("parent", a.parent());
        Map<String, Object> criteria = new LinkedHashMap<String, Object>();
        List<Object> req = new ArrayList<Object>();
        for (Map.Entry<String, AdvancementDefinition.Criterion> e : a.criteria().entrySet()) {
            AdvancementDefinition.Criterion c = e.getValue();
            switch (c.kind()) {
                case HAS_ITEM: {
                    String v = c.value();
                    Object pred = f == Format.V1201 ? (v.startsWith("#") ? obj("tag", v.substring(1)) : obj("items", arr(v))) : obj("items", v);
                    criteria.put(e.getKey(), obj("conditions", obj("items", arr(pred)), "trigger", "minecraft:inventory_changed"));
                    break;
                }
                case TICK: criteria.put(e.getKey(), obj("trigger", "minecraft:tick")); break;
                default: criteria.put(e.getKey(), obj("trigger", "minecraft:impossible"));
            }
            req.add(arr(e.getKey()));
        }
        m.put("criteria", criteria);
        Map<String, Object> d = new LinkedHashMap<String, Object>();
        d.put("announce_to_chat", a.announce());
        if (a.background() != null) d.put("background", f.old() ? textureFile(a.background()) : a.background());
        d.put("description", a.descriptionKey() != null ? obj("translate", a.descriptionKey()) : obj("text", a.description() == null ? "" : a.description()));
        d.put("frame", a.frame().name().toLowerCase(java.util.Locale.ROOT));
        d.put("hidden", a.hidden());
        d.put("icon", f == Format.V1201 ? obj("item", a.icon()) : obj("id", a.icon()));
        d.put("show_toast", a.toast());
        d.put("title", a.titleKey() != null ? obj("translate", a.titleKey()) : obj("text", a.title()));
        m.put("display", d);
        m.put("requirements", req);
        if (a.rewardExperience() > 0 || !a.rewardRecipes().isEmpty() || a.rewardLoot() != null) {
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            if (a.rewardExperience() > 0) r.put("experience", a.rewardExperience());
            if (!a.rewardRecipes().isEmpty()) r.put("recipes", new ArrayList<Object>(a.rewardRecipes()));
            if (a.rewardLoot() != null) r.put("loot", arr(a.rewardLoot()));
            m.put("rewards", r);
        }
        return m;
    }

    static String textureFile(String id) {
        Identifier i = Identifier.parse(id);
        if (i.path().startsWith("textures/")) return id;
        return i.namespace() + ":textures/" + i.path() + ".png";
    }

    // ---- worldgen ----

    static void feature(Format f, FeatureEntry fe, Map<String, String> out) {
        String cfDir = f == Format.V26_3 ? "worldgen/feature" : "worldgen/configured_feature";
        Identifier id = fe.id();
        if (fe.ore() != null) {
            OreDefinition o = fe.ore();
            List<Object> targets = new ArrayList<Object>();
            if (o.target() == OreDefinition.Target.STONE) {
                targets.add(oreTarget(f, o.block(), "minecraft:stone_ore_replaceables"));
                if (o.deepslateBlock() != null) targets.add(oreTarget(f, o.deepslateBlock(), "minecraft:deepslate_ore_replaceables"));
            } else if (o.target() == OreDefinition.Target.DEEPSLATE) targets.add(oreTarget(f, o.block(), "minecraft:deepslate_ore_replaceables"));
            else if (o.target() == OreDefinition.Target.NETHERRACK) targets.add(oreTarget(f, o.block(), "minecraft:base_stone_nether"));
            else targets.add(obj("state", state(f, o.block()), "target", obj("block", "minecraft:end_stone", "predicate_type", "minecraft:block_match")));
            Map<String, Object> cfg = obj("discard_chance_on_air_exposure", o.discardOnAirChance(), "size", o.veinSize(), "targets", targets);
            out.put(path(id, cfDir), Json.write(configured(f, "minecraft:ore", cfg)));
            Map<String, Object> height = obj("type", o.triangle() ? "minecraft:trapezoid" : "minecraft:uniform",
                    "max_inclusive", obj("absolute", o.maxY()), "min_inclusive", obj("absolute", o.minY()));
            out.put(path(id, "worldgen/placed_feature"), Json.write(obj("feature", id.toString(), "placement", arr(
                    obj("type", "minecraft:count", "count", o.veinsPerChunk()), obj("type", "minecraft:in_square"),
                    obj("type", "minecraft:height_range", "height", height), obj("type", "minecraft:biome")))));
        } else if (fe.patch() != null) {
            PatchDefinition p = fe.patch();
            Object filter = p.onlyOn() == null ? air(f)
                    : obj("type", "minecraft:all_of", "predicates", arr(air(f), obj("type", "minecraft:matching_blocks", "blocks", p.onlyOn(), "offset", arr(0, -1, 0))));
            List<Object> placement = arr();
            if (p.rarity() > 1) placement.add(obj("type", "minecraft:rarity_filter", "chance", p.rarity()));
            placement.add(obj("type", "minecraft:in_square"));
            placement.add(obj("type", "minecraft:heightmap", "heightmap", "WORLD_SURFACE_WG"));
            placement.add(obj("type", "minecraft:biome"));
            if (f.old()) {
                Map<String, Object> simple = obj("type", "minecraft:simple_block", "config", obj("to_place", obj("type", "minecraft:simple_state_provider", "state", obj("Name", p.block()))));
                Map<String, Object> cfg = obj("feature", obj("feature", simple, "placement", arr(obj("type", "minecraft:block_predicate_filter", "predicate", filter))),
                        "tries", p.tries(), "xz_spread", p.xzSpread(), "y_spread", p.ySpread());
                out.put(path(id, cfDir), Json.write(obj("type", "minecraft:random_patch", "config", cfg)));
            } else {
                if (f == Format.V26_3) out.put(path(id, cfDir), Json.write(obj("type", "minecraft:simple_block", "to_place", obj("id", p.block()))));
                else out.put(path(id, cfDir), Json.write(obj("type", "minecraft:simple_block", "config", obj("to_place", obj("type", "minecraft:simple_state_provider", "state", obj("Name", p.block()))))));
                placement.add(obj("type", "minecraft:count", "count", p.tries()));
                Map<String, Object> xz = trapezoid(p.xzSpread()), y = trapezoid(p.ySpread());
                if (f == Format.V26_3) placement.add(obj("type", "minecraft:offset", "x", xz, "y", y, "z", trapezoid(p.xzSpread())));
                else placement.add(obj("type", "minecraft:random_offset", "xz_spread", xz, "y_spread", y));
                placement.add(obj("type", "minecraft:block_predicate_filter", "predicate", filter));
            }
            out.put(path(id, "worldgen/placed_feature"), Json.write(obj("feature", id.toString(), "placement", placement)));
        } else {
            if (fe.featureJson() != null) out.put(path(id, cfDir), fe.featureJson());
            out.put(path(id, "worldgen/placed_feature"), fe.placedJson());
        }
    }

    static Map<String, Object> trapezoid(int spread) { return obj("type", "minecraft:trapezoid", "max", spread, "min", -spread, "plateau", 0); }
    static Map<String, Object> air(Format f) {
        return f.old() ? obj("type", "minecraft:matching_blocks", "blocks", "minecraft:air") : obj("type", "minecraft:matching_block_tag", "tag", "minecraft:air");
    }
    static Object state(Format f, String block) { return f == Format.V26_3 ? block : obj("Name", block); }
    static Map<String, Object> oreTarget(Format f, String block, String tag) {
        return obj("state", state(f, block), "target", obj("predicate_type", "minecraft:tag_match", "tag", tag));
    }
    static Map<String, Object> configured(Format f, String type, Map<String, Object> cfg) {
        if (f == Format.V26_3) { Map<String, Object> m = obj("type", type); m.putAll(cfg); return m; }
        return obj("type", type, "config", cfg);
    }

    // ---- enchantments (1.21+) ----

    static void enchantment(Format f, Identifier id, EnchantmentDefinition d, Map<String, String> out, Map<String, Set<String>> tags) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("anvil_cost", d.anvilCost());
        m.put("description", obj("translate", "enchantment." + id.namespace() + "." + id.path()));
        m.put("effects", new LinkedHashMap<String, Object>());
        if (!d.exclusiveWith().isEmpty()) {
            Identifier ex = Identifier.of(id.namespace(), "exclusive_set/" + id.path());
            tag(tags, path(ex, "tags/enchantment"), d.exclusiveWith().toArray(new String[0]));
            m.put("exclusive_set", "#" + ex);
        }
        m.put("max_cost", obj("base", d.maxCostBase(), "per_level_above_first", d.maxCostPerLevel()));
        m.put("max_level", d.maxLevel());
        m.put("min_cost", obj("base", d.minCostBase(), "per_level_above_first", d.minCostPerLevel()));
        m.put("slots", arr(slot(d.target())));
        m.put("supported_items", "#minecraft:enchantable/" + itemTag(d.target()));
        m.put("weight", d.weight());
        out.put(path(id, "enchantment"), Json.write(m));
        String me = id.toString();
        if (d.curse()) tag(tags, path(Identifier.parse("minecraft:curse"), "tags/enchantment"), me);
        if (d.treasure()) tag(tags, path(Identifier.parse("minecraft:treasure"), "tags/enchantment"), me);
        else {
            tag(tags, path(Identifier.parse("minecraft:non_treasure"), "tags/enchantment"), me);
            tag(tags, path(Identifier.parse("minecraft:on_mob_spawn_equipment"), "tags/enchantment"), me);
            tag(tags, path(Identifier.parse("minecraft:on_traded_equipment"), "tags/enchantment"), me);
        }
        if (d.tradeable()) tag(tags, path(Identifier.parse("minecraft:tradeable"), "tags/enchantment"), me);
        if (d.discoverable()) tag(tags, path(Identifier.parse("minecraft:on_random_loot"), "tags/enchantment"), me);
    }

    static void tag(Map<String, Set<String>> tags, String p, String... values) {
        Set<String> s = tags.get(p);
        if (s == null) { s = new LinkedHashSet<String>(); tags.put(p, s); }
        for (String v : values) s.add(v);
    }

    /**
     * @param t target
     * @return the 1.21+/26.x {@code #minecraft:enchantable/...} item tag path
     */
    public static String itemTag(EnchantmentTarget t) {
        switch (t) {
            case WEAPON: return "sharp_weapon";
            case MINING: return "mining";
            case ARMOR: return "armor";
            case HEAD: return "head_armor";
            case CHEST: return "chest_armor";
            case LEGS: return "leg_armor";
            case FEET: return "foot_armor";
            case BOW: return "bow";
            case CROSSBOW: return "crossbow";
            case TRIDENT: return "trident";
            case FISHING_ROD: return "fishing";
            default: return "durability";
        }
    }

    /**
     * @param t target
     * @return the equipment slot group name ({@code mainhand}, {@code armor}, ...)
     */
    public static String slot(EnchantmentTarget t) {
        switch (t) {
            case ARMOR: return "armor";
            case HEAD: return "head";
            case CHEST: return "chest";
            case LEGS: return "legs";
            case FEET: return "feet";
            case DURABILITY: return "any";
            default: return "mainhand";
        }
    }
}
