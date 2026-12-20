package dev.keystone.adapter.v26;

import dev.keystone.api.Mods;
import dev.keystone.api.data.Advancements;
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;
import dev.keystone.api.enchantment.Enchantments;
import dev.keystone.api.worldgen.Worldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;

/**
 * Stage 6 server checks for the Starloom showcase mods (Java {@code starloom}, Python {@code starloompy}): data,
 * ore and biome changes, enchantments and the two mods talking to each other. Same checks on every version.
 */
final class StarloomStage6Smoke {
    private StarloomStage6Smoke() {}

    static void check(String what, boolean ok) { SmokeTest.check(what, ok); }
    static dev.keystone.api.Identifier ks(String id) { return dev.keystone.api.Identifier.parse(id); }
    static net.minecraft.resources.Identifier rl(String id) { return net.minecraft.resources.Identifier.parse(id); }
    static Block block(String id) { return BuiltInRegistries.BLOCK.getValue(rl(id)); }
    static net.minecraft.world.item.Item item(String id) { return BuiltInRegistries.ITEM.getValue(rl(id)); }
    static net.minecraft.world.entity.Entity mob(ServerLevel level, String id) { return ((net.minecraft.world.entity.EntityType<?>) (BuiltInRegistries.ENTITY_TYPE.getValue(rl(id)))).create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND); }
    static boolean hasAdv(MinecraftServer server, String id) { return server.getAdvancements().get(rl(id)) != null; }
    static boolean compatible(String a, String b) { return net.minecraft.world.item.enchantment.Enchantment.areCompatible(Enchant26.holder(ks(a)).get(), Enchant26.holder(ks(b)).get()); }
    static boolean enchantPresent(String id) { return Enchant26.holder(ks(id)).isPresent(); }
    static boolean spawnHas(String biome, String type) { return Stage6Smoke.spawnPresent(biome, type, net.minecraft.util.random.WeightedList.of()); }
    static int stat(String field) {
        try { return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.starloom.StarloomStats", true, StarloomStage6Smoke.class.getClassLoader()).getField(field).get(null)).get(); }
        catch (ReflectiveOperationException e) { return -1; }
    }
    static String peerAnswer() {
        try { return String.valueOf(Class.forName("com.example.starloom.StarloomStats", true, StarloomStage6Smoke.class.getClassLoader()).getField("peerAnswer").get(null)); }
        catch (ReflectiveOperationException e) { return e.toString(); }
    }
    static String pyStat(String key) { return Stage6Smoke.py("repr(__import__('starloompy.main').main.stats.get('" + key + "'))"); }

    static void run(MinecraftServer server, ServerLevel level, ServerPlayer fake, net.minecraft.commands.CommandSourceStack asPlayer, String n, boolean py, int chunk) {
        String who = py ? "Starloom (Python)" : "Starloom";
        for (String r : new String[]{"star_shard", "star_glass", "star_loom", "star_needle", "star_shard_from_ore", "star_shard_from_ore_blasting", "star_shard_cutting"})
            check(who + " recipe " + n + ":" + r + " loaded", Stage6Smoke.recipe(server, n + ":" + r));

        check(who + " item tag " + n + ":star_materials has star_shard and amethyst_shard, not stick",
                Tags.contains(TagType.ITEM, ks(n + ":star_materials"), ks(n + ":star_shard")) && Tags.contains(TagType.ITEM, ks(n + ":star_materials"), ks("minecraft:amethyst_shard"))
                        && !Tags.contains(TagType.ITEM, ks(n + ":star_materials"), ks("minecraft:stick")));
        check(who + " block tags: star_ore and star_glass are #minecraft:mineable/pickaxe (stone kept), star_blocks has the loom",
                Tags.contains(TagType.BLOCK, ks("minecraft:mineable/pickaxe"), ks(n + ":star_ore")) && Tags.contains(TagType.BLOCK, ks("minecraft:mineable/pickaxe"), ks("minecraft:stone"))
                        && Tags.contains(TagType.BLOCK, ks(n + ":star_blocks"), ks(n + ":star_loom")));
        check(who + " entity type tag " + n + ":star_creatures has star_mite", Tags.contains(TagType.ENTITY_TYPE, ks(n + ":star_creatures"), ks(n + ":star_mite")));
        check(who + " enchantment tags: star_edge is #minecraft:non_treasure, both are #" + n + ":stargazer_enchantments",
                Tags.contains(TagType.ENCHANTMENT, ks("minecraft:non_treasure"), ks(n + ":star_edge"))
                        && Tags.contains(TagType.ENCHANTMENT, ks(n + ":stargazer_enchantments"), ks(n + ":star_edge")) && Tags.contains(TagType.ENCHANTMENT, ks(n + ":stargazer_enchantments"), ks(n + ":star_ward")));

        net.minecraft.world.item.Item shard = item(n + ":star_shard");
        for (String t : new String[]{"blocks/star_ore", "blocks/star_glass", "blocks/star_loom", "entities/star_mite"})
            check(who + " loot table " + n + ":" + t + " loaded", Stage6Smoke.loot(server, n + ":" + t) != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        var oreDrops = SmokeTest.blockDrops(block(n + ":star_ore").defaultBlockState(), level, new BlockPos(0, 200, 0), null);
        check(who + " star_ore drops shards: " + oreDrops, oreDrops.stream().anyMatch(s -> s.is(shard)));
        var loomDrops = SmokeTest.blockDrops(block(n + ":star_loom").defaultBlockState(), level, new BlockPos(0, 200, 0), null);
        check(who + " star_loom drops itself: " + loomDrops, loomDrops.stream().anyMatch(s -> s.is(block(n + ":star_loom").asItem())));
        String chest = py ? "minecraft:chests/shipwreck_treasure" : "minecraft:chests/spawn_bonus_chest";
        boolean injected = false, vanilla = false;
        for (int i = 0; i < 12 && !(injected && vanilla); i++) for (var s : Stage6Smoke.rollChest(level, chest)) { if (s.is(shard)) injected = true; else vanilla = true; }
        check(who + " loot injection: " + chest + " rolls a star shard and still vanilla loot", injected && vanilla);

        for (String a : new String[]{"root", "shard_collector", "first_weave"}) check(who + " advancement " + n + ":" + a + " loaded", hasAdv(server, n + ":" + a));
        var pw = new Wrappers.PlayerW(fake);
        Advancements.revoke(pw, ks(n + ":first_weave"));
        boolean before = Advancements.has(pw, ks(n + ":first_weave"));
        boolean granted = Advancements.grant(pw, ks(n + ":first_weave"));
        boolean after = Advancements.has(pw, ks(n + ":first_weave"));
        Advancements.revoke(pw, ks(n + ":first_weave"));
        check(who + " advancement grant/has/revoke: " + before + " -> " + after, !before && granted && after && !Advancements.has(pw, ks(n + ":first_weave")));

        check(who + " placed features star_ore and star_blooms registered", Stage6Smoke.placed(server, n + ":star_ore") && Stage6Smoke.placed(server, n + ":star_blooms"));
        check(who + " biome modification: plains generates star_ore, ocean does not", Stage6Smoke.biomeHasFeature(server, "minecraft:plains", n + ":star_ore") && !Stage6Smoke.biomeHasFeature(server, "minecraft:ocean", n + ":star_ore"));
        check(who + " biome modification: meadow, cherry_grove and forest generate star_blooms, desert does not",
                Stage6Smoke.biomeHasFeature(server, "minecraft:meadow", n + ":star_blooms") && Stage6Smoke.biomeHasFeature(server, "minecraft:cherry_grove", n + ":star_blooms")
                        && Stage6Smoke.biomeHasFeature(server, "minecraft:forest", n + ":star_blooms") && !Stage6Smoke.biomeHasFeature(server, "minecraft:desert", n + ":star_blooms"));
        String gone = py ? "minecraft:ore_dirt" : "minecraft:ore_gravel";
        check(who + " remove_feature: meadow lost " + gone + ", plains kept it", !Stage6Smoke.biomeHasFeature(server, "minecraft:meadow", gone) && Stage6Smoke.biomeHasFeature(server, "minecraft:plains", gone));
        check(who + " add_spawn: star_mite in meadow and cherry_grove", spawnHas("minecraft:meadow", n + ":star_mite") && spawnHas("minecraft:cherry_grove", n + ":star_mite"));

        var reg = dev.keystone.api.registry.Registries.enchantments();
        check(who + " enchantments registered: star_edge max " + reg.get(ks(n + ":star_edge")).map(e -> e.maxLevel()).orElse(-1) + ", star_ward max " + reg.get(ks(n + ":star_ward")).map(e -> e.maxLevel()).orElse(-1),
                reg.get(ks(n + ":star_edge")).map(e -> e.maxLevel() == 3).orElse(false) && reg.get(ks(n + ":star_ward")).map(e -> e.maxLevel() == 2).orElse(false)
                        && enchantPresent(n + ":star_edge") && enchantPresent(n + ":star_ward"));
        check(who + " star_edge is exclusive with sharpness (via #minecraft:exclusive_set/damage) but not unbreaking", !compatible(n + ":star_edge", "minecraft:sharpness") && compatible(n + ":star_edge", "minecraft:unbreaking"));
        var needle = new Wrappers.StackW(new net.minecraft.world.item.ItemStack(item(n + ":star_needle")));
        check(who + " Enchantments.apply/level/all: " + (Enchantments.apply(needle, ks(n + ":star_edge"), 2) ? Enchantments.all(needle) : "failed"),
                Enchantments.level(needle, ks(n + ":star_edge")) == 2 && Enchantments.all(needle).get(ks(n + ":star_edge")) == 2);
        check(who + " Enchantments.book(star_ward 1)", Enchantments.level(Enchantments.book(ks(n + ":star_ward"), 1), ks(n + ":star_ward")) == 1);
        fake.setItemInHand(InteractionHand.MAIN_HAND, needle.mc());
        var mobEntity = mob(level, n + ":star_mite");
        if (mobEntity instanceof net.minecraft.world.entity.LivingEntity le) {
            le.setPos(0.5, 201, 2.5);
            level.addFreshEntity(le);
            String hitsBefore = py ? pyStat("edge_hits") : String.valueOf(stat("EDGE_HITS"));
            float hp = le.getHealth();
            le.hurtServer(level, level.damageSources().playerAttack(fake), 1f);
            float dealt = hp - le.getHealth();
            String hitsAfter = py ? pyStat("edge_hits") : String.valueOf(stat("EDGE_HITS"));
            check(who + " Star Edge II damage bonus: dealt " + dealt + " (1 + 4)", Math.abs(dealt - 5f) < 0.01f);
            check(who + " Star Edge onHit ran (" + hitsBefore + " -> " + hitsAfter + ") and the target levitates", !hitsBefore.equals(hitsAfter) && le.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION));
            le.discard();
        } else check(who + " star_mite created for the enchantment test", false);
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        var circlet = new Wrappers.StackW(new net.minecraft.world.item.ItemStack(item(n + ":star_circlet")));
        Enchantments.apply(circlet, ks(n + ":star_ward"), 2);
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, circlet.mc());
        float reduced = Enchant26.modifyDamage(fake, level.damageSources().generic(), 10f);
        check(who + " Star Ward II protection: 10 -> " + reduced, Math.abs(reduced - 8f) < 0.01f);
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);

        enchantability(server, level, fake, asPlayer, n, who);

        check(who + " Mods.isLoaded(" + n + ") and " + n + ":api provided", Mods.isLoaded(n) && Mods.api(n + ":api").isPresent());
        boolean both = SmokeTest.hasModPublic("starloom") && SmokeTest.hasModPublic("starloompy");
        if (py) {
            check("Java Mods.call(starloompy:api) -> " + Mods.call("starloompy:api", "java"), "starloompy greets java".equals(String.valueOf(Mods.call("starloompy:api", "java"))));
            if (both) {
                check("Python got starloom:api -> " + pyStat("peer_answer"), pyStat("peer_answer").contains("Starloom greets starloompy"));
                check("inter-mod messages reached Starloom (Python): " + pyStat("messages"), !pyStat("messages").equals("None") && !pyStat("messages").equals("0"));
            }
            SmokeTest.cmdPublic(server, asPlayer, "pystarloo tour");
            tourCheck(fake, "Starloom (Python)", "starloompy");
            stoneColumn(level, chunk);
            int ore0 = Stage6Smoke.countBlocks(level, block("starloompy:star_ore"), chunk, chunk, -32, 72);
            SmokeTest.cmdPublic(server, asPlayer, "pystarloo stage6");
            int ore1 = Stage6Smoke.countBlocks(level, block("starloompy:star_ore"), chunk, chunk, -32, 72);
            String self = pyStat("stage6");
            check("Starloom (Python) stage 6 self-test: " + self, self.startsWith("{") && self.contains("True") && !self.contains("False"));
            check("Starloom (Python) ks.Worldgen.place put star_ore veins down: " + ore0 + " -> " + ore1, ore1 > ore0);
        } else {
            if (both) {
                check("Starloom called starloompy:api -> " + peerAnswer(), "starloompy greets starloom".equals(peerAnswer()));
                check("Python mod called starloom:api (API_CALLS=" + stat("API_CALLS") + ")", stat("API_CALLS") > 0);
                check("inter-mod messages reached Starloom (MESSAGES=" + stat("MESSAGES") + ")", stat("MESSAGES") > 0);
            }
            stoneColumn(level, chunk);
            int ore0 = Stage6Smoke.countBlocks(level, block("starloom:star_ore"), chunk, chunk, -32, 72);
            boolean ok = Worldgen.place(new Wrappers.WorldW(level), ks("starloom:star_ore"), new dev.keystone.api.world.BlockPos(chunk * 16, 0, chunk * 16));
            int ore1 = Stage6Smoke.countBlocks(level, block("starloom:star_ore"), chunk, chunk, -32, 72);
            check("Starloom Worldgen.place put star_ore veins down: " + ore0 + " -> " + ore1 + " (returned " + ok + ")", ok && ore1 > ore0);
            var biome = Worldgen.biomeAt(new Wrappers.WorldW(level), new dev.keystone.api.world.BlockPos(0, 64, 0));
            check("Starloom Worldgen.biomeAt = " + biome, biome != null);
            SmokeTest.cmdPublic(server, asPlayer, "starloom tour");
            tourCheck(fake, "Starloom", "starloom");
        }
    }

    static net.minecraft.world.item.ItemStack held(ServerPlayer fake, String item) {
        net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(item(item));
        fake.setItemInHand(InteractionHand.MAIN_HAND, s);
        return s;
    }

    static java.util.Set<String> tableOffers(ServerLevel level, net.minecraft.world.item.ItemStack stack) {
        var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var out = new java.util.TreeSet<String>();
        for (var i : net.minecraft.world.item.enchantment.EnchantmentHelper.getAvailableEnchantmentResults(30, stack,
                reg.listElements().map(h -> (net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment>) h))) out.add(i.enchantment().getRegisteredName());
        return out;
    }

    /** Runs {@code stack} and a book through a real anvil menu and returns the output stack. */
    static net.minecraft.world.item.ItemStack anvil(ServerPlayer fake, net.minecraft.world.item.ItemStack stack, String bookId, int bookLevel) {
        var menu = new net.minecraft.world.inventory.AnvilMenu(77, fake.getInventory());
        menu.getSlot(0).set(stack.copy());
        menu.getSlot(1).set(((Wrappers.StackW) Enchantments.book(ks(bookId), bookLevel)).mc());
        return menu.getSlot(2).getItem().copy();
    }

    /** Keystone tools and armour must be enchantable through /enchant, the enchanting table and the anvil like vanilla ones. */
    static void enchantability(MinecraftServer server, ServerLevel level, ServerPlayer fake, net.minecraft.commands.CommandSourceStack asPlayer, String n, String who) {
        String[][] cases = {{"star_needle", n + ":star_edge", "minecraft:sharpness", "minecraft:unbreaking", "minecraft:looting"},
                {"star_circlet", n + ":star_ward", "minecraft:protection", "minecraft:unbreaking"}};
        for (String[] c : cases) {
            String item = n + ":" + c[0];
            for (int i = 1; i < c.length; i++) {
                held(fake, item);
                SmokeTest.cmdPublic(server, asPlayer, "enchant @s " + c[i] + " 1");
                int lv = Enchantments.level(new Wrappers.StackW(fake.getMainHandItem()), ks(c[i]));
                check(who + " /enchant " + c[i] + " works on " + c[0] + " (level " + lv + ")", lv == 1);
                check(who + " Enchantments.canApply(" + c[0] + ", " + c[i] + ")", Enchantments.canApply(new Wrappers.StackW(new net.minecraft.world.item.ItemStack(item(item))), ks(c[i])));
            }
            var fresh = new net.minecraft.world.item.ItemStack(item(item));
            var offers = tableOffers(level, fresh);
            boolean all = fresh.isEnchantable();
            for (int i = 1; i < c.length; i++) all &= offers.contains(c[i]);
            check(who + " enchanting table offers for " + c[0] + " at power 30: " + offers, all);
            for (int i = 1; i < c.length; i++) {
                var out = anvil(fake, fresh, c[i], 1);
                int lv = Enchantments.level(new Wrappers.StackW(out), ks(c[i]));
                check(who + " anvil combines a " + c[i] + " book onto " + c[0] + " (level " + lv + ")", lv == 1);
            }
        }
        // Sweeping Edge is minecraft:sweeping on 1.20.1 and minecraft:sweeping_edge later: the 1.21+ name must work on every version.
        held(fake, n + ":star_needle");
        SmokeTest.cmdPublic(server, asPlayer, "enchant @s minecraft:sweeping_edge 1");
        int sweep = Enchantments.level(new Wrappers.StackW(fake.getMainHandItem()), ks("minecraft:sweeping_edge"));
        check(who + " /enchant minecraft:sweeping_edge works on star_needle (level " + sweep + ")", sweep == 1);
        check(who + " Enchantments.canApply(star_needle, minecraft:sweeping_edge)", Enchantments.canApply(new Wrappers.StackW(new net.minecraft.world.item.ItemStack(item(n + ":star_needle"))), ks("minecraft:sweeping_edge")));
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        var exclusive = anvil(fake, new net.minecraft.world.item.ItemStack(item(n + ":star_needle")), n + ":star_edge", 1);
        var clash = anvil(fake, exclusive, "minecraft:sharpness", 1);
        check(who + " anvil refuses sharpness on a star_edge needle (exclusive set)", Enchantments.level(new Wrappers.StackW(clash), ks("minecraft:sharpness")) == 0);
        fake.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
    }

    /** The tour kit goes through the same eligibility check as /enchant, so its needle and circlet must carry the full set. */
    static void tourCheck(ServerPlayer fake, String who, String n) {
        boolean needle = fake.getInventory().hasAnyMatching(s -> s.is(item(n + ":star_needle")) && Enchantments.level(new Wrappers.StackW(s), ks(n + ":star_edge")) == 2
                && Enchantments.level(new Wrappers.StackW(s), ks("minecraft:unbreaking")) == 2 && Enchantments.level(new Wrappers.StackW(s), ks("minecraft:looting")) == 1);
        boolean circlet = fake.getInventory().hasAnyMatching(s -> s.is(item(n + ":star_circlet")) && Enchantments.level(new Wrappers.StackW(s), ks(n + ":star_ward")) == 2
                && Enchantments.level(new Wrappers.StackW(s), ks("minecraft:protection")) == 1);
        check(who + " tour needle has Star Edge II, Unbreaking II, Looting I", needle);
        check(who + " tour circlet has Star Ward II, Protection I", circlet);
    }

    static void stoneColumn(ServerLevel level, int chunk) { Stage6Smoke.stoneColumn(level, chunk, chunk, -32, 72); }
}
