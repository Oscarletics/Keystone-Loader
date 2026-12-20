package dev.keystone.loader.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.AdvancementDefinition;
import dev.keystone.api.data.Advancements;
import dev.keystone.api.data.DataFiles;
import dev.keystone.api.data.GeneratedData;
import dev.keystone.api.data.LootPool;
import dev.keystone.api.data.LootTables;
import dev.keystone.api.data.Recipes;
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.enchantment.EnchantmentTarget;
import dev.keystone.api.worldgen.OreDefinition;
import dev.keystone.api.worldgen.PatchDefinition;
import dev.keystone.api.worldgen.Worldgen;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DataPackWriterTest {
    static Identifier id(String s) { return Identifier.parse(s); }

    @BeforeEach void setUp() {
        GeneratedData.resetForTests();
        Recipes.shaped(id("t:torch")).pattern("G", "S").key('G', "t:pie").key('S', "#minecraft:planks").result("minecraft:torch", 4).register();
        Recipes.shapeless(id("t:mix")).ingredient("minecraft:sugar").ingredient("#minecraft:eggs").result("t:pie").register();
        Recipes.smelting(id("t:glass"), "t:pie", "minecraft:glass", 0.1f, 200);
        Recipes.stonecutting(id("t:cut"), "minecraft:stone", "t:pie", 2);
        Tags.add(TagType.ITEM, id("minecraft:piglin_loved"), "t:pie");
        Tags.add(TagType.ITEM, id("minecraft:piglin_loved"), "t:cake");
        Tags.add(TagType.BIOME, id("t:glowing"), "minecraft:plains", "#minecraft:is_forest");
        LootTables.blockDropsSelf(id("t:lamp"));
        LootTables.entityDrops(id("t:mite"), "minecraft:glow_berries", 0, 2);
        LootTables.inject(id("minecraft:chests/simple_dungeon"), LootPool.rolls(1).item("t:pie", 1, 1, 3).chance(0.5f));
        Advancements.register(id("t:root"), AdvancementDefinition.builder().icon("t:pie").title("Root").onJoin("join").build());
        Advancements.register(id("t:pie"), AdvancementDefinition.builder().parent("t:root").icon("t:pie").title("Pie").description("Get a pie")
                .hasItem("pie", "t:pie").impossible("code").rewardExperience(5).build());
        Worldgen.ore(id("t:ore"), OreDefinition.builder().block("t:lamp").deepslateBlock("t:lamp2").veinSize(5).veinsPerChunk(6).height(0, 64).build());
        Worldgen.patch(id("t:patch"), PatchDefinition.builder().block("t:lamp").onlyOn("minecraft:grass_block").tries(12).rarity(4).build());
        DataFiles.add("data/t/damage_type/zap.json", "{\"message_id\": \"zap\"}");
    }

    static Map<String, EnchantmentDefinition> none() { return null; }

    Map<String, String> gen(DataPackWriter.Format f) {
        Map<Identifier, EnchantmentDefinition> e = new LinkedHashMap<>();
        e.put(id("t:edge"), EnchantmentDefinition.builder().target(EnchantmentTarget.WEAPON).maxLevel(3).exclusiveWith("minecraft:sharpness").build());
        Map<String, String> out = DataPackWriter.generate(f, e, p -> p.endsWith("chests/simple_dungeon.json") ? "{\"type\":\"minecraft:chest\",\"pools\":[{\"rolls\":1,\"entries\":[]}]}" : null);
        for (Map.Entry<String, String> x : out.entrySet()) MiniJson.check(x.getKey(), x.getValue());
        return out;
    }

    @Test void folderNamesFollowTheVersion() {
        Map<String, String> a = gen(DataPackWriter.Format.V1201);
        assertTrue(a.containsKey("data/t/recipes/torch.json"));
        assertTrue(a.containsKey("data/t/loot_tables/blocks/lamp.json"));
        assertTrue(a.containsKey("data/t/advancements/pie.json"));
        assertTrue(a.containsKey("data/minecraft/tags/items/piglin_loved.json"));
        assertTrue(a.containsKey("data/t/worldgen/configured_feature/ore.json"));
        assertFalse(a.containsKey("data/t/enchantment/edge.json"), "1.20.1 registers enchantments in code");
        Map<String, String> b = gen(DataPackWriter.Format.V26_3);
        assertTrue(b.containsKey("data/t/recipe/torch.json"));
        assertTrue(b.containsKey("data/t/loot_table/blocks/lamp.json"));
        assertTrue(b.containsKey("data/minecraft/tags/item/piglin_loved.json"));
        assertTrue(b.containsKey("data/t/tags/worldgen/biome/glowing.json"));
        assertTrue(b.containsKey("data/t/worldgen/feature/ore.json"));
        assertTrue(b.containsKey("data/t/enchantment/edge.json"));
        assertTrue(b.containsKey("data/t/damage_type/zap.json"));
    }

    @Test void recipeFormats() {
        String old = gen(DataPackWriter.Format.V1201).get("data/t/recipes/torch.json");
        assertTrue(old.contains("\"item\": \"t:pie\"") && old.contains("\"tag\": \"minecraft:planks\""), old);
        assertTrue(gen(DataPackWriter.Format.V1201).get("data/t/recipes/glass.json").contains("\"result\": \"minecraft:glass\""));
        String r1211 = gen(DataPackWriter.Format.V1211).get("data/t/recipe/torch.json");
        assertTrue(r1211.contains("\"id\": \"minecraft:torch\"") && r1211.contains("\"item\": \"t:pie\""), r1211);
        String r26 = gen(DataPackWriter.Format.V26_1).get("data/t/recipe/torch.json");
        assertTrue(r26.contains("\"G\": \"t:pie\"") && r26.contains("\"S\": \"#minecraft:planks\""), r26);
    }

    @Test void tagsMergeAndEnchantmentTags() {
        String t = gen(DataPackWriter.Format.V26_1).get("data/minecraft/tags/item/piglin_loved.json");
        assertTrue(t.contains("t:pie") && t.contains("t:cake") && t.contains("\"replace\": false"), t);
        Map<String, String> b = gen(DataPackWriter.Format.V1211);
        assertTrue(b.get("data/minecraft/tags/enchantment/non_treasure.json").contains("t:edge"));
        assertTrue(b.get("data/t/tags/enchantment/exclusive_set/edge.json").contains("minecraft:sharpness"));
        assertTrue(b.get("data/t/enchantment/edge.json").contains("#minecraft:enchantable/sharp_weapon"));
    }

    @Test void lootFormatsAndInjection() {
        String o = gen(DataPackWriter.Format.V1211).get("data/t/loot_table/entities/mite.json");
        assertTrue(o.contains("\"function\": \"minecraft:set_count\""), o);
        String n = gen(DataPackWriter.Format.V26_3).get("data/t/loot_table/entities/mite.json");
        assertTrue(n.contains("\"modifier\"") && !n.contains("\"function\""), n);
        String blk = gen(DataPackWriter.Format.V26_3).get("data/t/loot_table/blocks/lamp.json");
        assertTrue(blk.contains("\"condition\"") && blk.contains("minecraft:survives_explosion"), blk);
        String inj = gen(DataPackWriter.Format.V1201).get("data/minecraft/loot_tables/chests/simple_dungeon.json");
        assertTrue(inj.contains("t:pie") && inj.contains("\"entries\":[]"), inj);
    }

    @Test void injectIntoEmptyPools() {
        String s = DataPackWriter.injectPools("{\"pools\": []}", java.util.Collections.<Object>singletonList(Json.obj("rolls", 1)));
        MiniJson.check("x", s);
        assertTrue(s.contains("\"rolls\": 1"));
    }

    @Test void advancementFormats() {
        String a = gen(DataPackWriter.Format.V1201).get("data/t/advancements/root.json");
        assertTrue(a.contains("textures/gui/advancements/backgrounds/stone.png") && a.contains("\"item\": \"t:pie\""), a);
        String b = gen(DataPackWriter.Format.V26_3).get("data/t/advancement/root.json");
        assertTrue(b.contains("\"minecraft:gui/advancements/backgrounds/stone\"") && b.contains("\"id\": \"t:pie\""), b);
        assertTrue(gen(DataPackWriter.Format.V26_3).get("data/t/advancement/pie.json").contains("minecraft:impossible"));
    }

    @Test void worldgenFormats() {
        String o = gen(DataPackWriter.Format.V1211).get("data/t/worldgen/configured_feature/ore.json");
        assertTrue(o.contains("\"config\"") && o.contains("\"Name\": \"t:lamp2\""), o);
        String n = gen(DataPackWriter.Format.V26_3).get("data/t/worldgen/feature/ore.json");
        assertTrue(!n.contains("\"config\"") && n.contains("\"state\": \"t:lamp\""), n);
        assertTrue(gen(DataPackWriter.Format.V1201).get("data/t/worldgen/configured_feature/patch.json").contains("minecraft:random_patch"));
        assertTrue(gen(DataPackWriter.Format.V26_1).get("data/t/worldgen/placed_feature/patch.json").contains("minecraft:random_offset"));
        assertTrue(gen(DataPackWriter.Format.V26_3).get("data/t/worldgen/placed_feature/patch.json").contains("minecraft:offset"));
        assertEquals(2, GeneratedData.biomeModifications().size());
    }

    @Test void formatForGame() {
        assertEquals(DataPackWriter.Format.V1201, DataPackWriter.Format.forGame("1.20.1"));
        assertEquals(DataPackWriter.Format.V1211, DataPackWriter.Format.forGame("1.21.1"));
        assertEquals(DataPackWriter.Format.V26_1, DataPackWriter.Format.forGame("26.1.2"));
        assertEquals(DataPackWriter.Format.V26_1, DataPackWriter.Format.forGame("26.2"));
        assertEquals(DataPackWriter.Format.V26_3, DataPackWriter.Format.forGame("26.3"));
        assertEquals(DataPackWriter.Format.V26_3, DataPackWriter.Format.forGame("26.4"));
        assertEquals(DataPackWriter.Format.V26_3, DataPackWriter.Format.forGame("26.4.1"));
    }

    @Test void writesAndReplacesFiles() throws Exception {
        Path dir = Files.createTempDirectory("kgen");
        Files.createDirectories(dir.resolve("data/old"));
        Files.write(dir.resolve("data/old/x.json"), "{}".getBytes());
        DataPackWriter.write(dir, gen(DataPackWriter.Format.V26_3));
        assertFalse(Files.exists(dir.resolve("data/old/x.json")));
        assertTrue(Files.exists(dir.resolve("data/t/recipe/torch.json")));
        assertTrue(Files.exists(dir.resolve("pack.mcmeta")));
    }

    @Test void validation() {
        assertThrows(IllegalStateException.class, () -> Recipes.shaped(id("t:bad")).pattern("X").result("t:pie").build());
        assertThrows(IllegalArgumentException.class, () -> Recipes.shaped(id("t:torch")).pattern("G").key('G', "t:pie").result("t:pie").register());
        assertThrows(IllegalArgumentException.class, () -> LootPool.rolls(0));
        assertThrows(IllegalStateException.class, () -> AdvancementDefinition.builder().icon("t:pie").title("x").build());
        assertThrows(IllegalArgumentException.class, () -> DataFiles.add("assets/x.json", "{}"));
    }

    /** Minimal JSON syntax check. */
    static final class MiniJson {
        final String s; int i;
        MiniJson(String s) { this.s = s; }
        static void check(String name, String s) {
            MiniJson j = new MiniJson(s);
            try { j.value(); j.ws(); if (j.i != s.length()) throw new IllegalStateException("trailing text at " + j.i); }
            catch (RuntimeException e) { fail(name + " is not valid JSON: " + e.getMessage() + "\n" + s); }
        }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        void value() {
            ws(); char c = s.charAt(i);
            if (c == '{') { i++; ws(); if (s.charAt(i) == '}') { i++; return; } while (true) { ws(); str(); ws(); expect(':'); value(); ws(); if (s.charAt(i) == ',') { i++; continue; } expect('}'); return; } }
            if (c == '[') { i++; ws(); if (s.charAt(i) == ']') { i++; return; } while (true) { value(); ws(); if (s.charAt(i) == ',') { i++; continue; } expect(']'); return; } }
            if (c == '"') { str(); return; }
            if (s.startsWith("true", i)) { i += 4; return; } if (s.startsWith("false", i)) { i += 5; return; } if (s.startsWith("null", i)) { i += 4; return; }
            int st = i; while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw new IllegalStateException("unexpected '" + c + "' at " + i);
        }
        void str() { expect('"'); while (s.charAt(i) != '"') { if (s.charAt(i) == '\\') i++; i++; } i++; }
        void expect(char c) { if (s.charAt(i) != c) throw new IllegalStateException("expected '" + c + "' at " + i + " got '" + s.charAt(i) + "'"); i++; }
    }
}
