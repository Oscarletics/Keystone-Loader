package com.example.glowberries;

import dev.keystone.api.Identifier;
import dev.keystone.api.ModContext;
import dev.keystone.api.Mods;
import dev.keystone.api.data.AdvancementDefinition;
import dev.keystone.api.data.Advancements;
import dev.keystone.api.data.LootPool;
import dev.keystone.api.data.LootTables;
import dev.keystone.api.data.Recipes;
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.enchantment.EnchantmentTarget;
import dev.keystone.api.entity.EntityCategory;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.worldgen.BiomeModifications;
import dev.keystone.api.worldgen.BiomeSelector;
import dev.keystone.api.worldgen.OreDefinition;
import dev.keystone.api.worldgen.PatchDefinition;
import dev.keystone.api.worldgen.Worldgen;

/**
 * Stage 6 content for the example: recipes, tags, loot, advancements, worldgen, enchantments and inter-mod
 * hooks, all written once against the Keystone API.
 */
final class GlowWorld {
    private GlowWorld() {}

    static final Identifier GLOWING_EDGE = Identifier.of("glowberries", "glowing_edge");
    static final Identifier BERRY_GUARD = Identifier.of("glowberries", "berry_guard");
    static final Identifier GLOW_ORE = Identifier.of("glowberries", "glow_ore");

    static void init(ModContext ctx) {
        // Recipes: one of each common kind.
        Recipes.shaped(Identifier.of("glowberries", "glow_jar")).pattern("GGG", "GBG", "GGG")
                .key('G', "minecraft:glass").key('B', "minecraft:glow_berries").result("glowberries:glow_jar").register();
        Recipes.shapeless(Identifier.of("glowberries", "glow_pie_quick")).ingredient("minecraft:glow_berries")
                .ingredient("minecraft:glow_berries").ingredient("minecraft:sugar").ingredient("minecraft:egg")
                .result("glowberries:glow_pie", 2).group("glow_pie").register();
        Recipes.smelting(Identifier.of("glowberries", "glow_berries_from_ore"), "glowberries:glow_ore", "minecraft:glow_berries", 0.7f, 200);
        Recipes.blasting(Identifier.of("glowberries", "glow_berries_from_ore_blasting"), "glowberries:glow_ore", "minecraft:glow_berries", 0.7f, 100);
        Recipes.stonecutting(Identifier.of("glowberries", "glow_lamp_from_glowstone"), "minecraft:glowstone", "glowberries:glow_lamp", 1);

        // Tags.
        Tags.add(TagType.ITEM, Identifier.of("glowberries", "glowing_foods"), "glowberries:glow_pie", "minecraft:glow_berries");
        Tags.add(TagType.BLOCK, Identifier.of("minecraft", "mineable/pickaxe"), "glowberries:glow_ore");
        Tags.add(TagType.BLOCK, Identifier.of("minecraft", "needs_stone_tool"), "glowberries:glow_ore");

        // Loot: the ore drops berries, mites drop berries, dungeon chests gain a pie.
        LootTables.blockDrops(GLOW_ORE, "minecraft:glow_berries", 1, 3);
        LootTables.entityDrops(Identifier.of("glowberries", "glow_mite"), "minecraft:glow_berries", 0, 2);
        LootTables.inject(Identifier.of("minecraft", "chests/simple_dungeon"), LootPool.rolls(1).item("glowberries:glow_pie", 1, 1, 2));

        // Advancements: a tab of our own.
        Advancements.register(Identifier.of("glowberries", "root"), AdvancementDefinition.builder()
                .icon("glowberries:glow_pie").titleKey("advancements.glowberries.root.title").descriptionKey("advancements.glowberries.root.description")
                .hasItem("berries", "minecraft:glow_berries").toast(false).announce(false).build());
        Advancements.register(Identifier.of("glowberries", "glow_ore"), AdvancementDefinition.builder()
                .parent("glowberries:root").icon("glowberries:glow_ore").title("Shiny Rock").description("Mine Glow Ore")
                .hasItem("ore", "glowberries:glow_ore").rewardExperience(10).build());
        Advancements.register(Identifier.of("glowberries", "mite_friend"), AdvancementDefinition.builder()
                .parent("glowberries:root").icon("glowberries:glow_mite_spawn_egg").title("Mite Friend").description("Summon a Glow Mite with /glow mite")
                .frame(AdvancementDefinition.Frame.GOAL).impossible("granted_by_code").build());

        // Worldgen: an ore, a berry patch, a spawn and a removed spawn.
        Worldgen.ore(GLOW_ORE, OreDefinition.builder().block("glowberries:glow_ore").veinSize(6).veinsPerChunk(6).height(-32, 72).triangle().build());
        Worldgen.patch(Identifier.of("glowberries", "glow_berry_patch"), PatchDefinition.builder().block("minecraft:sweet_berry_bush")
                .onlyOn("minecraft:grass_block").tries(24).spread(5, 2).rarity(6).biomes(BiomeSelector.of("minecraft:plains", "minecraft:meadow")).build());
        BiomeModifications.addSpawn(BiomeSelector.of("minecraft:plains"), Identifier.of("minecraft", "fox"), EntityCategory.CREATURE, 3, 1, 2);
        BiomeModifications.removeSpawn(BiomeSelector.of("minecraft:meadow"), Identifier.of("minecraft", "donkey"));

        // Enchantments: a weapon one with damage and hit hooks, a helmet one with protection.
        Registries.enchantments().register("glowing_edge", EnchantmentDefinition.builder()
                .target(EnchantmentTarget.WEAPON).maxLevel(3).weight(4).cost(10, 8, 40, 8)
                .exclusiveWith("minecraft:sharpness")
                .damageBonus((level, target) -> 1.5f * level)
                .onHit((attacker, target, level) -> {
                    GlowStats.ENCHANT_HITS.incrementAndGet();
                    target.addEffect(Identifier.of("minecraft", "glowing"), 40 * level, 0);
                })
                .build());
        Registries.enchantments().register("berry_guard", EnchantmentDefinition.builder()
                .target(EnchantmentTarget.HEAD).maxLevel(2).weight(3).treasure()
                .exclusiveWith("#minecraft:exclusive_set/armor")
                .protection((level, source) -> 0.1f * level)
                .build());

        // Cross-mod: publish an API, use pythonberries' when it shows up, and exchange messages.
        Mods.provide("glowberries:api", new GlowApi());
        Mods.whenAvailable("pythonberries:api", api -> {
            if (Mods.api("pythonberries:api", java.util.function.Function.class).isPresent()) {
                Object answer = Mods.call("pythonberries:api", "glowberries");
                GlowStats.pythonAnswer = String.valueOf(answer);
                ctx.logger().info("pythonberries:api answered {}", answer);
            }
        });
        ctx.interMod().onMessage(m -> {
            GlowStats.MESSAGES.incrementAndGet();
            ctx.logger().info("Glow Berries got message {} from {}: {}", m.method(), m.sender(), m.payload());
            if ("ping".equals(m.method())) ctx.interMod().send(m.sender(), "pong", "glow says hi");
        });
        if (Mods.isLoaded("pythonberries")) ctx.interMod().send("pythonberries", "hello", "from glowberries " + ctx.info().version());
        ctx.logger().info("Glow Berries sees {} mod(s); pythonberries loaded: {}", Mods.all().size(), Mods.isLoaded("pythonberries"));
    }
}
