package dev.keystone.adapter.v1201;

import dev.keystone.api.Mods;
import dev.keystone.api.data.Advancements;
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;
import dev.keystone.api.enchantment.Enchantments;
import dev.keystone.api.worldgen.Worldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Server smoke checks for stage 6: data, worldgen, enchantments and cross-mod hooks. */
final class Stage6Smoke {
    private Stage6Smoke() {}

    static void check(String what, boolean ok) { SmokeTest.check(what, ok); }
    static dev.keystone.api.Identifier ks(String id) { return dev.keystone.api.Identifier.parse(id); }

    static boolean recipe(MinecraftServer server, String id) {
        return server.getRecipeManager().byKey(ResourceLocation.tryParse(id)).isPresent();
    }

    static net.minecraft.world.level.storage.loot.LootTable loot(MinecraftServer server, String id) {
        return server.getLootData().getLootTable(ResourceLocation.tryParse(id));
    }

    static List<net.minecraft.world.item.ItemStack> rollChest(ServerLevel level, String table) {
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        return new ArrayList<>(loot(level.getServer(), table).getRandomItems(params));
    }

    static boolean placed(MinecraftServer server, String id) {
        return server.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).get(ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.tryParse(id))).isPresent();
    }

    static boolean biomeHasFeature(MinecraftServer server, String biome, String feature) {
        var b = server.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, ResourceLocation.tryParse(biome)));
        if (b.isEmpty()) return false;
        for (var set : b.get().value().getGenerationSettings().features())
            for (var h : set) if (h.unwrapKey().map(k -> k.location().toString().equals(feature)).orElse(false)) return true;
        return false;
    }

    static boolean spawnPresent(String biome, String type, net.minecraft.util.random.WeightedRandomList<net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData> start) {
        var t = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.tryParse(type));
        for (var w : Entities1201.withNatural(start, MobCategory.CREATURE, ks(biome)).unwrap()) if (w.type == t) return true;
        return false;
    }

    static net.minecraft.util.random.WeightedRandomList<net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData> one(String type) {
        List<net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData> l = new ArrayList<>();
        l.add(new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.tryParse(type)), 1, 1, 2));
        return net.minecraft.util.random.WeightedRandomList.create(l);
    }

    static int countBlocks(ServerLevel level, Block block, int cx, int cz, int minY, int maxY) {
        int n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx * 16; x < cx * 16 + 16; x++) for (int z = cz * 16; z < cz * 16 + 16; z++) for (int y = minY; y <= maxY; y++)
            if (level.getBlockState(p.set(x, y, z)).is(block)) n++;
        return n;
    }

    /** Fills a chunk's column with stone so ore placement works on any world type (superflat too). */
    static void stoneColumn(ServerLevel level, int cx, int cz, int minY, int maxY) {
        level.getChunk(cx, cz);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = cx * 16; x < cx * 16 + 16; x++) for (int z = cz * 16; z < cz * 16 + 16; z++) for (int y = minY; y <= maxY; y++)
            level.setBlock(p.set(x, y, z), Blocks.STONE.defaultBlockState(), 2 | 16);
    }

    static void run(MinecraftServer server, ServerLevel level, ServerPlayer fake, net.minecraft.commands.CommandSourceStack asPlayer) {
        check("pack keystone/generated enabled", server.getPackRepository().getSelectedIds().contains("keystone/generated"));
        for (String r : new String[]{"glowberries:glow_jar", "glowberries:glow_pie_quick", "glowberries:glow_berries_from_ore",
                "glowberries:glow_berries_from_ore_blasting", "glowberries:glow_lamp_from_glowstone"})
            check("generated recipe " + r + " loaded", recipe(server, r));
        check("item tag glowberries:glowing_foods has glow_pie", Tags.contains(TagType.ITEM, ks("glowberries:glowing_foods"), ks("glowberries:glow_pie")));
        check("item tag glowberries:glowing_foods has minecraft:glow_berries", Tags.contains(TagType.ITEM, ks("glowberries:glowing_foods"), ks("minecraft:glow_berries")));
        check("block tag minecraft:mineable/pickaxe gained glow_ore and kept stone",
                Tags.contains(TagType.BLOCK, ks("minecraft:mineable/pickaxe"), ks("glowberries:glow_ore")) && Tags.contains(TagType.BLOCK, ks("minecraft:mineable/pickaxe"), ks("minecraft:stone")));
        check("tag lookup is negative for glow_lamp", !Tags.contains(TagType.ITEM, ks("glowberries:glowing_foods"), ks("glowberries:glow_lamp")));
        check("biome tag lookup: plains is in #minecraft:is_overworld", Tags.contains(TagType.BIOME, ks("minecraft:is_overworld"), ks("minecraft:plains")));

        var ore = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse("glowberries:glow_ore"));
        check("generated loot table glowberries:blocks/glow_ore loaded", loot(server, "glowberries:blocks/glow_ore") != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        var drops = Block.getDrops(ore.defaultBlockState(), level, new BlockPos(0, 200, 0), null);
        check("glow_ore drops glow berries: " + drops, drops.stream().anyMatch(s -> s.is(net.minecraft.world.item.Items.GLOW_BERRIES)));
        check("generated loot table glowberries:entities/glow_mite loaded", loot(server, "glowberries:entities/glow_mite") != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        var pie = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("glowberries:glow_pie"));
        boolean injected = false, vanilla = false;
        for (int i = 0; i < 5 && !(injected && vanilla); i++) for (var s : rollChest(level, "minecraft:chests/simple_dungeon")) {
            if (s.is(pie)) injected = true; else vanilla = true;
        }
        check("loot injection: simple_dungeon rolls glow_pie and still vanilla loot", injected && vanilla);

        var adv = server.getAdvancements();
        check("generated advancements glowberries:root and mite_friend loaded",
                adv.getAdvancement(ResourceLocation.tryParse("glowberries:root")) != null && adv.getAdvancement(ResourceLocation.tryParse("glowberries:mite_friend")) != null);
        var pw = new Wrappers.PlayerW(fake);
        Advancements.revoke(pw, ks("glowberries:mite_friend"));
        boolean before = Advancements.has(pw, ks("glowberries:mite_friend"));
        boolean granted = Advancements.grant(pw, ks("glowberries:mite_friend"));
        boolean after = Advancements.has(pw, ks("glowberries:mite_friend"));
        Advancements.revoke(pw, ks("glowberries:mite_friend"));
        check("advancement grant/has/revoke: " + before + " -> " + after + " -> " + Advancements.has(pw, ks("glowberries:mite_friend")),
                !before && granted && after && !Advancements.has(pw, ks("glowberries:mite_friend")));

        check("placed features glowberries:glow_ore and glow_berry_patch registered", placed(server, "glowberries:glow_ore") && placed(server, "glowberries:glow_berry_patch"));
        check("biome modification: plains generates glowberries:glow_ore", biomeHasFeature(server, "minecraft:plains", "glowberries:glow_ore"));
        check("biome modification: plains generates glowberries:glow_berry_patch", biomeHasFeature(server, "minecraft:plains", "glowberries:glow_berry_patch"));
        check("biome modification: nether_wastes does not get the overworld ore", !biomeHasFeature(server, "minecraft:nether_wastes", "glowberries:glow_ore"));
        check("biome spawn added: fox in plains", spawnPresent("minecraft:plains", "minecraft:fox", net.minecraft.util.random.WeightedRandomList.create()));
        var donkey = one("minecraft:donkey");
        check("biome spawn removed: donkey from meadow (kept in plains)", !spawnPresent("minecraft:meadow", "minecraft:donkey", donkey) && spawnPresent("minecraft:plains", "minecraft:donkey", donkey));
        int cx = 40, cz = 40;
        stoneColumn(level, cx, cz, -32, 72);
        int oreBefore = countBlocks(level, ore, cx, cz, -32, 72);
        boolean placedOk = Worldgen.place(new Wrappers.WorldW(level), ks("glowberries:glow_ore"), new dev.keystone.api.world.BlockPos(cx * 16, 0, cz * 16));
        int oreAfter = countBlocks(level, ore, cx, cz, -32, 72);
        check("Worldgen.place(glowberries:glow_ore) placed ore veins: " + oreBefore + " -> " + oreAfter + " (returned " + placedOk + ")", placedOk && oreAfter > oreBefore);
        var biome = Worldgen.biomeAt(new Wrappers.WorldW(level), new dev.keystone.api.world.BlockPos(0, 64, 0));
        check("Worldgen.biomeAt = " + biome, biome != null);

        var reg = dev.keystone.api.registry.Registries.enchantments();
        check("enchantment glowberries:glowing_edge in the Keystone registry (max " + reg.get(ks("glowberries:glowing_edge")).map(e -> e.maxLevel()).orElse(-1) + ")",
                reg.get(ks("glowberries:glowing_edge")).map(e -> e.maxLevel() == 3 && e.definition() != null).orElse(false));
        check("vanilla enchantment minecraft:sharpness visible (max " + reg.get(ks("minecraft:sharpness")).map(e -> e.maxLevel()).orElse(-1) + ")",
                reg.get(ks("minecraft:sharpness")).map(e -> e.maxLevel() == 5).orElse(false));
        check("enchantment glowberries:glowing_edge loaded into the game registry", Enchant1201.holder(ks("glowberries:glowing_edge")).isPresent());
        check("enchantment tag: glowing_edge is in #minecraft:non_treasure (resolved by Keystone on 1.20.1)", Tags.contains(TagType.ENCHANTMENT, ks("minecraft:non_treasure"), ks("glowberries:glowing_edge")));
        check("enchantment tag: berry_guard (treasure) is in #minecraft:treasure and not in #minecraft:non_treasure",
                Tags.contains(TagType.ENCHANTMENT, ks("minecraft:treasure"), ks("glowberries:berry_guard")) && !Tags.contains(TagType.ENCHANTMENT, ks("minecraft:non_treasure"), ks("glowberries:berry_guard")));
        check("vanilla enchantment tags exist on 1.20.1: sharpness is in #minecraft:exclusive_set/damage", Tags.contains(TagType.ENCHANTMENT, ks("minecraft:exclusive_set/damage"), ks("minecraft:sharpness")));
        var blade = new Wrappers.StackW(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("glowberries:glow_blade"))));
        boolean applied = Enchantments.apply(blade, ks("glowberries:glowing_edge"), 2);
        check("Enchantments.apply/level/all: " + Enchantments.all(blade), applied && Enchantments.level(blade, ks("glowberries:glowing_edge")) == 2
                && Enchantments.all(blade).get(ks("glowberries:glowing_edge")) == 2);
        var book = Enchantments.book(ks("glowberries:berry_guard"), 1);
        check("Enchantments.book(berry_guard 1) = " + book + " " + Enchantments.all(book), Enchantments.level(book, ks("glowberries:berry_guard")) == 1);
        var guard = Enchant1201.game(ks("glowberries:berry_guard")).get();
        check("Berry Guard is exclusive with vanilla protection via #minecraft:exclusive_set/armor, not with unrelated enchantments",
                !guard.isCompatibleWith(Enchant1201.game(ks("minecraft:protection")).get()) && guard.isCompatibleWith(Enchant1201.game(ks("minecraft:unbreaking")).get()));
        var edgeInst = new net.minecraft.world.item.enchantment.EnchantmentInstance(Enchant1201.game(ks("glowberries:glowing_edge")).get(), 1);
        check("exact enchantment weight honoured on 1.20.1: glowing_edge weight 4 -> " + edgeInst.getWeight().asInt() + " (the UNCOMMON rarity would be 5)", edgeInst.getWeight().asInt() == 4);
        var sharp = new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 1);
        check("vanilla enchantments keep their rarity weight: sharpness " + sharp.getWeight().asInt(), sharp.getWeight().asInt() == 10);
        fake.setItemInHand(InteractionHand.MAIN_HAND, blade.mc());
        var mite = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.tryParse("glowberries:glow_mite")).create(level);
        if (mite instanceof net.minecraft.world.entity.LivingEntity le) {
            le.setPos(0.5, 201, 2.5);
            level.addFreshEntity(le);
            int hits = glowStat("ENCHANT_HITS");
            float hp = le.getHealth();
            le.hurt(level.damageSources().playerAttack(fake), 1f);
            float dealt = hp - le.getHealth();
            check("Glowing Edge II damage bonus: dealt " + dealt + " (1 + 3 bonus)", Math.abs(dealt - 4f) < 0.01f);
            check("Glowing Edge onHit ran (ENCHANT_HITS " + hits + " -> " + glowStat("ENCHANT_HITS") + ") and target glows",
                    glowStat("ENCHANT_HITS") > hits && le.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING));
            le.discard();
        } else check("glow_mite created for the enchantment test", false);
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        var cap = new Wrappers.StackW(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("glowberries:glow_cap"))));
        Enchantments.apply(cap, ks("glowberries:berry_guard"), 2);
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, cap.mc());
        float reduced = Enchant1201.modifyDamage(fake, level.damageSources().generic(), 10f);
        check("Berry Guard II protection: 10 -> " + reduced, Math.abs(reduced - 8f) < 0.01f);
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);

        check("Mods.isLoaded(glowberries), minecraft and keystone", Mods.isLoaded("glowberries") && Mods.isLoaded("minecraft") && Mods.isLoaded("keystone"));
        check("Mods.isLoaded(glowberries, >=0.0.1) and not <0.0.1", Mods.isLoaded("glowberries", ">=0.0.1") && !Mods.isLoaded("glowberries", "<0.0.1"));
        check("Mods.all lists " + Mods.all().size() + " mods", Mods.all().size() >= 3);
        check("glowberries:api provided", Mods.api("glowberries:api").isPresent());
        if (SmokeTest.hasModPublic("pythonberries")) {
            check("Python mod called glowberries:api (API_CALLS=" + glowStat("API_CALLS") + ")", glowStat("API_CALLS") > 0);
            check("glowberries called pythonberries:api -> " + glowAnswer(), "pythonberries greets glowberries".equals(glowAnswer()));
            check("inter-mod messages reached glowberries (MESSAGES=" + glowStat("MESSAGES") + ")", glowStat("MESSAGES") > 0);
            pythonChecks(server, level, fake, asPlayer);
        }
    }

    static String py(String expr) {
        try { return dev.keystone.loader.python.PythonSupport.host(Stage6Smoke.class.getClassLoader()).eval(expr); }
        catch (Exception e) { return "error: " + e; }
    }

    /** The pure-Python mod's stage 6 content, plus its own self-test of the Python wrappers. */
    static void pythonChecks(MinecraftServer server, ServerLevel level, ServerPlayer fake, net.minecraft.commands.CommandSourceStack asPlayer) {
        for (String r : new String[]{"pythonberries:python_pie_quick", "pythonberries:python_jar", "pythonberries:python_pie_from_ore", "pythonberries:snake_lamp_from_glass"})
            check("Python recipe " + r + " loaded", recipe(server, r));
        check("Python tag pythonberries:snake_foods has python_pie and sweet_berries",
                Tags.contains(TagType.ITEM, ks("pythonberries:snake_foods"), ks("pythonberries:python_pie")) && Tags.contains(TagType.ITEM, ks("pythonberries:snake_foods"), ks("minecraft:sweet_berries")));
        check("Python block tag: python_ore is #minecraft:mineable/pickaxe", Tags.contains(TagType.BLOCK, ks("minecraft:mineable/pickaxe"), ks("pythonberries:python_ore")));
        var pyOre = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse("pythonberries:python_ore"));
        var pyPie = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("pythonberries:python_pie"));
        var drops = Block.getDrops(pyOre.defaultBlockState(), level, new BlockPos(0, 200, 0), null);
        check("python_ore drops python pies: " + drops, drops.stream().anyMatch(s -> s.is(pyPie)));
        check("Python loot table pythonberries:entities/python_mite loaded", loot(server, "pythonberries:entities/python_mite") != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        boolean injected = false, vanilla = false;
        for (int i = 0; i < 8 && !(injected && vanilla); i++) for (var s : rollChest(level, "minecraft:chests/abandoned_mineshaft")) {
            if (s.is(pyPie)) injected = true; else vanilla = true;
        }
        check("Python loot injection: abandoned_mineshaft rolls python_pie and still vanilla loot", injected && vanilla);
        var adv = server.getAdvancements();
        check("Python advancements pythonberries:root and snake_charmer loaded",
                adv.getAdvancement(ResourceLocation.tryParse("pythonberries:root")) != null && adv.getAdvancement(ResourceLocation.tryParse("pythonberries:snake_charmer")) != null);
        check("Python placed features python_ore and python_berry_patch registered", placed(server, "pythonberries:python_ore") && placed(server, "pythonberries:python_berry_patch"));
        check("Python biome modification: plains generates pythonberries:python_ore", biomeHasFeature(server, "minecraft:plains", "pythonberries:python_ore"));
        check("Python biome modification: ocean does not (excluded)", !biomeHasFeature(server, "minecraft:ocean", "pythonberries:python_ore"));
        check("Python biome modification: taiga generates python_berry_patch", biomeHasFeature(server, "minecraft:taiga", "pythonberries:python_berry_patch"));
        check("Python remove_feature: snowy_plains lost ore_coal_upper, plains kept it",
                !biomeHasFeature(server, "minecraft:snowy_plains", "minecraft:ore_coal_upper") && biomeHasFeature(server, "minecraft:plains", "minecraft:ore_coal_upper"));
        check("Python add_spawn: rabbit in forest", spawnPresent("minecraft:forest", "minecraft:rabbit", net.minecraft.util.random.WeightedRandomList.create()));
        var wolves = one("minecraft:wolf");
        check("Python remove_spawn: wolf gone from forest, kept in taiga", !spawnPresent("minecraft:forest", "minecraft:wolf", wolves) && spawnPresent("minecraft:taiga", "minecraft:wolf", wolves));

        var reg = dev.keystone.api.registry.Registries.enchantments();
        check("Python enchantment pythonberries:venom_bite registered (max " + reg.get(ks("pythonberries:venom_bite")).map(e -> e.maxLevel()).orElse(-1) + ")",
                reg.get(ks("pythonberries:venom_bite")).map(e -> e.maxLevel() == 2).orElse(false) && Enchant1201.holder(ks("pythonberries:venom_bite")).isPresent());
        var fang = new Wrappers.StackW(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("pythonberries:python_fang"))));
        Enchantments.apply(fang, ks("pythonberries:venom_bite"), 2);
        fake.setItemInHand(InteractionHand.MAIN_HAND, fang.mc());
        var mite = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.tryParse("pythonberries:python_mite")).create(level);
        if (mite instanceof net.minecraft.world.entity.LivingEntity le) {
            le.setPos(0.5, 201, 2.5);
            level.addFreshEntity(le);
            String hitsBefore = py("__import__('pythonberries.main').main.stats.get('venom_hits', 0)");
            float hp = le.getHealth();
            le.hurt(level.damageSources().playerAttack(fake), 1f);
            float dealt = hp - le.getHealth();
            String hitsAfter = py("__import__('pythonberries.main').main.stats.get('venom_hits', 0)");
            check("Python Venom Bite II damage_bonus: dealt " + dealt + " (1 + 2 bonus)", Math.abs(dealt - 3f) < 0.01f);
            check("Python Venom Bite on_hit ran (" + hitsBefore + " -> " + hitsAfter + ") and target is poisoned",
                    !hitsBefore.equals(hitsAfter) && le.hasEffect(net.minecraft.world.effect.MobEffects.POISON));
            le.discard();
        } else check("python_mite created for the enchantment test", false);
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);

        check("Python got glowberries:api -> " + py("__import__('pythonberries.main').main.stats.get('glow_answer')"),
                py("__import__('pythonberries.main').main.stats.get('glow_answer')").contains("Glow Berries greets pythonberries"));
        check("Java Mods.call(pythonberries:api) -> " + Mods.call("pythonberries:api", "java"), "pythonberries greets java".equals(String.valueOf(Mods.call("pythonberries:api", "java"))));
        check("inter-mod messages reached Python (" + py("__import__('pythonberries.main').main.stats.get('messages', 0)") + ")",
                !py("__import__('pythonberries.main').main.stats.get('messages', 0)").equals("0"));

        stoneColumn(level, 44, 44, -32, 72);
        int before = countBlocks(level, pyOre, 44, 44, -32, 72);
        SmokeTest.cmdPublic(server, asPlayer, "pyberries stage6");
        int after = countBlocks(level, pyOre, 44, 44, -32, 72);
        String self = py("repr(__import__('pythonberries.main').main.stats.get('stage6'))");
        check("Python stage 6 self-test (Tags, mods, call, Enchantments, Advancements, Worldgen): " + self,
                self.startsWith("{") && self.contains("True") && !self.contains("False"));
        check("Python ks.Worldgen.place put python_ore veins down: " + before + " -> " + after, after > before);
    }

    static int glowStat(String f) { return SmokeTest.glowStatPublic(f); }
    static String glowAnswer() {
        try { return (String) Class.forName("com.example.glowberries.GlowStats", true, Stage6Smoke.class.getClassLoader()).getField("pythonAnswer").get(null); }
        catch (ReflectiveOperationException e) { return e.toString(); }
    }
}
