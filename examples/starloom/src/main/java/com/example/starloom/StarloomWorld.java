package com.example.starloom;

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
 * Starloom's Stage 6 content: recipes, tags, loot, advancements, ore and biome changes, two enchantments, and a
 * conversation with the Python twin. Everything is written once against the Keystone API; Keystone turns it into
 * the right data format for each Minecraft version.
 */
final class StarloomWorld {
    private StarloomWorld() {}

    static final Identifier STAR_ORE = Identifier.of("starloom", "star_ore");
    static final Identifier STAR_EDGE = Identifier.of("starloom", "star_edge");
    static final Identifier STAR_WARD = Identifier.of("starloom", "star_ward");
    static final Identifier FIRST_WEAVE = Identifier.of("starloom", "first_weave");
    static final String PEER = "starloompy";

    static void init(ModContext ctx) {
        recipes();
        tags();
        loot();
        advancements();
        worldgen();
        enchantments();
        crossMod(ctx);
    }

    private static void recipes() {
        // These replace the old hand-written recipe files, so every Minecraft version reads the right format.
        Recipes.shapeless(Identifier.of("starloom", "star_shard")).ingredient("minecraft:amethyst_shard").ingredient("minecraft:glowstone_dust")
                .result("starloom:star_shard", 2).register();
        Recipes.shaped(Identifier.of("starloom", "star_glass")).pattern("GGG", "GSG", "GGG")
                .key('G', "minecraft:glass").key('S', "starloom:star_shard").result("starloom:star_glass", 4).register();
        Recipes.shaped(Identifier.of("starloom", "star_loom")).pattern("PPP", "PSP", "PPP")
                .key('P', "minecraft:oak_planks").key('S', "starloom:star_shard").result("starloom:star_loom").register();
        Recipes.shaped(Identifier.of("starloom", "star_needle")).pattern("  S", " I ", "I  ")
                .key('S', "starloom:star_shard").key('I', "minecraft:iron_ingot").result("starloom:star_needle").register();
        Recipes.smelting(Identifier.of("starloom", "star_shard_from_ore"), "starloom:star_ore", "starloom:star_shard", 0.5f, 200);
        Recipes.blasting(Identifier.of("starloom", "star_shard_from_ore_blasting"), "starloom:star_ore", "starloom:star_shard", 0.5f, 100);
        Recipes.stonecutting(Identifier.of("starloom", "star_shard_cutting"), "minecraft:amethyst_block", "starloom:star_shard", 4);
    }

    private static void tags() {
        Tags.add(TagType.ITEM, Identifier.of("starloom", "star_materials"), "starloom:star_shard", "minecraft:amethyst_shard");
        Tags.add(TagType.BLOCK, Identifier.of("starloom", "star_blocks"), "starloom:star_glass", "starloom:star_loom", "starloom:star_ore");
        Tags.add(TagType.BLOCK, Identifier.of("minecraft", "mineable/pickaxe"), "starloom:star_ore", "starloom:star_glass");
        Tags.add(TagType.BLOCK, Identifier.of("minecraft", "needs_stone_tool"), "starloom:star_ore");
        Tags.add(TagType.ENTITY_TYPE, Identifier.of("starloom", "star_creatures"), "starloom:star_mite");
        // Enchantment tags work on every version (Keystone resolves them itself on 1.20.1).
        Tags.add(TagType.ENCHANTMENT, Identifier.of("starloom", "stargazer_enchantments"), "starloom:star_edge", "starloom:star_ward");
    }

    private static void loot() {
        LootTables.blockDropsSelf(Identifier.of("starloom", "star_glass"));
        LootTables.blockDropsSelf(Identifier.of("starloom", "star_loom"));
        LootTables.blockDrops(STAR_ORE, "starloom:star_shard", 1, 3);
        LootTables.entityDrops(Identifier.of("starloom", "star_mite"), "starloom:star_shard", 0, 1);
        LootTables.inject(Identifier.of("minecraft", "chests/spawn_bonus_chest"), LootPool.rolls(1).item("starloom:star_shard", 1, 1, 3));
    }

    private static void advancements() {
        Advancements.register(Identifier.of("starloom", "root"), AdvancementDefinition.builder()
                .icon("starloom:star_loom").titleKey("advancements.starloom.root.title").descriptionKey("advancements.starloom.root.description")
                .background("minecraft:block/amethyst_block").hasItem("shard", "starloom:star_shard").toast(false).announce(false).build());
        Advancements.register(Identifier.of("starloom", "shard_collector"), AdvancementDefinition.builder()
                .parent("starloom:root").icon("starloom:star_ore").title("Shard Collector").description("Pick up a Star Shard from the ore")
                .hasItem("shard", "starloom:star_shard").rewardExperience(5).build());
        Advancements.register(FIRST_WEAVE, AdvancementDefinition.builder()
                .parent("starloom:root").icon("starloom:star_needle").title("First Weave").description("Weave starlight with the Star Needle")
                .frame(AdvancementDefinition.Frame.GOAL).impossible("granted_by_code").rewardExperience(10).build());
    }

    private static void worldgen() {
        Worldgen.ore(STAR_ORE, OreDefinition.builder().block("starloom:star_ore").veinSize(5).veinsPerChunk(5).height(-16, 96).triangle()
                .biomes(BiomeSelector.overworld().excluding("#minecraft:is_ocean")).build());
        Worldgen.patch(Identifier.of("starloom", "star_blooms"), PatchDefinition.builder().block("minecraft:allium")
                .onlyOn("minecraft:grass_block").tries(12).spread(4, 2).rarity(8)
                .biomes(BiomeSelector.of("minecraft:meadow", "minecraft:cherry_grove", "minecraft:forest")).build());
        BiomeModifications.addSpawn(BiomeSelector.of("minecraft:meadow", "minecraft:cherry_grove"), Identifier.of("starloom", "star_mite"),
                EntityCategory.CREATURE, 4, 1, 2);
        BiomeModifications.removeFeature(BiomeSelector.of("minecraft:meadow"), Identifier.of("minecraft", "ore_gravel"));
    }

    private static void enchantments() {
        Registries.enchantments().register("star_edge", EnchantmentDefinition.builder()
                .target(EnchantmentTarget.WEAPON).maxLevel(3).weight(4).cost(10, 8, 40, 8)
                .exclusiveWith("#minecraft:exclusive_set/damage")
                .damageBonus((level, target) -> 2.0f * level)
                .onHit((attacker, target, level) -> {
                    StarloomStats.EDGE_HITS.incrementAndGet();
                    target.addEffect(Identifier.of("minecraft", "levitation"), 20 * level, 0);
                })
                .build());
        Registries.enchantments().register("star_ward", EnchantmentDefinition.builder()
                .target(EnchantmentTarget.HEAD).maxLevel(2).weight(2).cost(12, 10, 42, 10)
                .protection((level, source) -> 0.1f * level)
                .build());
    }

    private static void crossMod(ModContext ctx) {
        // Publish an API for other mods, use the Python twin's when it appears, and talk to it with messages.
        Mods.provide("starloom:api", new StarloomApi());
        Mods.whenAvailable(PEER + ":api", api -> {
            Object answer = Mods.call(PEER + ":api", "starloom");
            StarloomStats.peerAnswer = String.valueOf(answer);
            ctx.logger().info("{}:api answered {}", PEER, answer);
        });
        ctx.interMod().onMessage(m -> {
            StarloomStats.MESSAGES.incrementAndGet();
            ctx.logger().info("Starloom got message {} from {}: {}", m.method(), m.sender(), m.payload());
            if ("hello".equals(m.method())) ctx.interMod().send(m.sender(), "welcome", "Starloom (Java) is glad you are here");
        });
        if (Mods.isLoaded(PEER)) ctx.interMod().send(PEER, "hello", "from Starloom " + ctx.info().version());
    }

    /** Tells the Python twin (when loaded) that the loft was woven. @param ctx this mod's context @param who player name */
    static void announceWeave(ModContext ctx, String who) {
        if (Mods.isLoaded(PEER)) ctx.interMod().send(PEER, "weave", who);
    }
}
