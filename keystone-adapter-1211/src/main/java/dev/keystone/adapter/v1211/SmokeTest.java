package dev.keystone.adapter.v1211;

import com.mojang.authlib.GameProfile;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/** In-game checks run by {@code -Pkeystone.smokeTest=true}; every line is prefixed SMOKE. */
final class SmokeTest {
    private SmokeTest() {}
    static int failures;

    static void check(String what, boolean ok) { if (!ok) failures++; KeystoneLoader.log("SMOKE " + (ok ? "PASS " : "FAIL ") + what); }

    static void run(MinecraftServer server) {
        try { run0(server); } catch (Throwable t) { failures++; KeystoneLoader.log("SMOKE FAIL exception " + t); t.printStackTrace(); }
        finally { if (forcedSpawnChunk) server.overworld().setChunkForced(0, 0, false); }
        KeystoneLoader.log("SMOKE result: " + (failures == 0 ? "ALL PASSED" : failures + " FAILURE(S)"));
    }

    private static void run0(MinecraftServer server) {
        ResourceLocation pie = ResourceLocation.parse("glowberries:glow_pie"), lamp = ResourceLocation.parse("glowberries:glow_lamp");
        var pieItem = BuiltInRegistries.ITEM.get(pie);
        check("BuiltInRegistries.ITEM.get(glowberries:glow_pie) = " + pieItem + " food=" + pieItem.components().get(net.minecraft.core.component.DataComponents.FOOD),
                BuiltInRegistries.ITEM.containsKey(pie));
        var lampBlock = BuiltInRegistries.BLOCK.get(lamp);
        check("BuiltInRegistries.BLOCK.get(glowberries:glow_lamp) = " + lampBlock + " light=" + lampBlock.defaultBlockState().getLightEmission(),
                BuiltInRegistries.BLOCK.containsKey(lamp) && lampBlock.defaultBlockState().getLightEmission() == 15);
        check("block item glowberries:glow_lamp -> " + BuiltInRegistries.ITEM.get(lamp), BuiltInRegistries.ITEM.containsKey(lamp)
                && net.minecraft.world.item.Item.BY_BLOCK.get(lampBlock) == BuiltInRegistries.ITEM.get(lamp));

        CreativeModeTab food = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse("minecraft:food_and_drinks"));
        food.buildContents(new CreativeModeTab.ItemDisplayParameters(server.getWorldData().enabledFeatures(), true, server.registryAccess()));
        check("creative tab food_and_drinks contains glow_pie", food.getDisplayItems().stream().anyMatch(s -> s.is(pieItem)));

        ServerLevel level = server.overworld();
        BlockPos base = new BlockPos(0, 200, 0);
        level.getChunk(0, 0);
        level.setBlock(base, Blocks.AIR.defaultBlockState(), 3);
        cmd(server, server.createCommandSourceStack(), "setblock 0 200 0 glowberries:glow_lamp");
        check("setblock placed glow_lamp: state at 0,200,0 = " + level.getBlockState(base) + "", level.getBlockState(base).is(lampBlock));

        cmd(server, server.createCommandSourceStack(), "glow");

        ServerPlayer fake = new ServerPlayer(server, level, new GameProfile(UUID.nameUUIDFromBytes("keystone-smoke".getBytes()), "KeystoneSmoke"), ClientInformation.createDefault());
        // Mites and bolts spawn where the player stands, and a chunk only lists its entities once it is loaded for them.
        ensureEntitiesLoaded(level);
        fake.setPos(0.5, 201, 0.5);
        CommandSourceStack asPlayer = fake.createCommandSourceStack().withSource(server).withPermission(4);
        cmd(server, asPlayer, "glow");
        check("/glow as player gave pies: inventory has " + fake.getInventory().countItem(pieItem), fake.getInventory().countItem(pieItem) >= 1);
        int before = fake.getInventory().countItem(pieItem);
        cmd(server, asPlayer, "give @s glowberries:glow_pie 3");
        check("vanilla /give @s glowberries:glow_pie 3: inventory " + before + " -> " + fake.getInventory().countItem(pieItem), fake.getInventory().countItem(pieItem) == before + 3);

        BlockPos bush = new BlockPos(2, 200, 0);
        level.setBlock(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState(), 3);
        fake.gameMode.destroyBlock(bush);
        check("player broke sweet_berry_bush via ServerPlayerGameMode.destroyBlock (BLOCK_BREAK fired; see 'Berries!' above)", level.getBlockState(bush).isAir());

        var lt = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.parse("glowberries:blocks/glow_lamp")));
        check("loot table glowberries:blocks/glow_lamp loaded from the mod jar", lt != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        for (String r : new String[]{"glowberries:glow_pie", "glowberries:glow_lamp"})
            check("recipe " + r + " loaded from the mod jar", server.getRecipeManager().byKey(ResourceLocation.parse(r)).isPresent());
        check("pack keystone/glowberries enabled: " + server.getPackRepository().getSelectedIds(), server.getPackRepository().getSelectedIds().contains("keystone/glowberries"));
        cmd(server, asPlayer, "setblock 0 200 0 air destroy");
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(base).inflate(2));
        check("breaking glow_lamp drops it (loot table): " + drops.stream().map(e -> e.getItem().toString()).toList(), drops.stream().anyMatch(e -> e.getItem().is(BuiltInRegistries.ITEM.get(lamp))));
        try {
            Object ticks = Class.forName("com.example.glowberries.GlowStats", true, SmokeTest.class.getClassLoader()).getField("SERVER_TICKS").get(null);
            check("Mixin from the example mod ran (server ticks seen: " + ticks + ")", ((java.util.concurrent.atomic.AtomicInteger) ticks).get() > 0);
        } catch (ReflectiveOperationException e) { check("Mixin counter readable: " + e, false); }
        stage1Checks(server, level, fake, pieItem);
        var stack = new Wrappers.StackW(new ItemStack(pieItem, 5));
        check("ItemStack wrapper: " + stack + " item.id=" + stack.item().id() + " maxStack=" + stack.item().maxStackSize(), stack.count() == 5 && stack.item().id().toString().equals("glowberries:glow_pie"));
        if (hasMod("pythonberries")) pythonChecks(server, level, fake, asPlayer);
        if (hasMod("starloom")) starloomChecks(server, level, fake, asPlayer);
        if (hasMod("starloompy")) starloomPyChecks(server, level, fake, asPlayer);
        modContentChecks(server, level);
        savedDataChecks(server, level, fake);
        Stage6Smoke.run(server, level, fake, asPlayer);
        if (hasMod("starloom")) StarloomStage6Smoke.run(server, level, fake, asPlayer, "starloom", false, 42);
        if (hasMod("starloompy")) StarloomStage6Smoke.run(server, level, fake, asPlayer, "starloompy", true, 46);
    }

    /** Checks for the pure-Python example mod (same jar on every version). */
    /** Generic checks for converted mod content (Project Tester findings, Nov 2026), run when the mods are present. */
    private static void modContentChecks(MinecraftServer server, ServerLevel level) {
        int states = 0, broken = 0; String firstBroken = null;
        for (net.minecraft.world.level.block.Block b : BuiltInRegistries.BLOCK) {
            if (BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("minecraft")) continue;
            for (net.minecraft.world.level.block.state.BlockState st : b.getStateDefinition().getPossibleStates()) {
                states++;
                try { st.getFaceOcclusionShape(level, BlockPos.ZERO, net.minecraft.core.Direction.UP); } catch (RuntimeException e) { broken++; if (firstBroken == null) firstBroken = st + ": " + e; }
            }
        }
        if (states > 0) check("mod block states have shape caches: " + states + " state(s), " + broken + " without" + (firstBroken == null ? "" : " (" + firstBroken + ")"), broken == 0);
        ResourceLocation pot = ResourceLocation.parse("farmersdelight:cooking_pot");
        if (BuiltInRegistries.BLOCK.containsKey(pot)) {
            BlockPos c = new BlockPos(8, 200, 8), top = c.above();
            level.setBlock(c, BuiltInRegistries.BLOCK.get(pot).defaultBlockState(), 3);
            level.setBlock(top, Blocks.HOPPER.defaultBlockState(), 3);
            net.minecraft.world.level.block.entity.HopperBlockEntity h = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(top);
            h.setItem(0, new ItemStack(net.minecraft.world.item.Items.CARROT, 2));
            for (int i = 0; i < 40; i++) net.minecraft.world.level.block.entity.HopperBlockEntity.pushItemsTick(level, top, level.getBlockState(top), h);
            net.neoforged.neoforge.items.IItemHandler inv = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK.getCapability(level, c, null, null, net.minecraft.core.Direction.UP);
            int in = 0;
            if (inv != null) for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).is(net.minecraft.world.item.Items.CARROT)) in += inv.getStackInSlot(i).getCount();
            check("hopper -> farmersdelight:cooking_pot (item capability): " + in + " of 2 carrots moved", in == 2 && h.getItem(0).isEmpty());
            level.setBlock(top, Blocks.AIR.defaultBlockState(), 3);
            level.removeBlockEntity(c);
            level.setBlock(c, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void pythonChecks(MinecraftServer server, ServerLevel level, ServerPlayer fake, CommandSourceStack asPlayer) {
        check("Python runtime started for pythonberries (" + dev.keystone.loader.python.PythonSupport.startupMillis() + " ms to start GraalPy)", dev.keystone.loader.python.PythonSupport.startupMillis() >= 0);
        var ksPie = dev.keystone.api.registry.Registries.items().get(dev.keystone.api.Identifier.parse("pythonberries:python_pie"));
        check("Python-registered item pythonberries:python_pie (Keystone registry): " + ksPie.map(i -> i.id().toString()).orElse("missing"), ksPie.isPresent());
        var ksLamp = dev.keystone.api.registry.Registries.blocks().get(dev.keystone.api.Identifier.parse("pythonberries:snake_lamp"));
        check("Python-registered block pythonberries:snake_lamp light=" + ksLamp.map(b -> b.definition().light()).orElse(-1), ksLamp.isPresent() && ksLamp.get().definition().light() == 12);
        var pyPie = BuiltInRegistries.ITEM.get(ResourceLocation.parse("pythonberries:python_pie"));
        var pyLamp = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pythonberries:snake_lamp"));
        check("vanilla registry has pythonberries:python_pie = " + pyPie + " and snake_lamp = " + pyLamp, pyPie != net.minecraft.world.item.Items.AIR && pyLamp != Blocks.AIR);
        BlockPos at = new BlockPos(0, 202, 0);
        cmd(server, server.createCommandSourceStack(), "setblock 0 202 0 pythonberries:snake_lamp");
        check("setblock placed snake_lamp: " + level.getBlockState(at) + " light=" + level.getBlockState(at).getLightEmission(), level.getBlockState(at).is(pyLamp) && level.getBlockState(at).getLightEmission() == 12);
        int before = fake.getInventory().countItem(pyPie);
        cmd(server, asPlayer, "pyberries");
        check("Python command /pyberries gave 2 Python Pies: " + before + " -> " + fake.getInventory().countItem(pyPie), fake.getInventory().countItem(pyPie) == before + 2);
        cmd(server, server.createCommandSourceStack(), "pyberries");
        BlockPos bush = new BlockPos(4, 200, 0);
        level.setBlock(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState(), 3);
        before = fake.getInventory().countItem(pyPie);
        fake.gameMode.destroyBlock(bush);
        check("Python @mod.on(BLOCK_BREAK) handler gave a bonus pie for the berry bush: " + before + " -> " + fake.getInventory().countItem(pyPie), fake.getInventory().countItem(pyPie) == before + 1);
        check("pack keystone/pythonberries enabled", server.getPackRepository().getSelectedIds().contains("keystone/pythonberries"));
        cmd(server, asPlayer, "give @s pythonberries:snake_lamp 1");
        check("vanilla /give of the Python mod's block item works", fake.getInventory().countItem(pyLamp.asItem()) == 1);
            pythonJarChecks(level, fake);
    }



    private static void useBlock(ServerPlayer fake, ServerLevel level, BlockPos at, boolean sneak) {
        fake.setShiftKeyDown(sneak);
        fake.gameMode.useItemOn(fake, level, net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5), net.minecraft.core.Direction.UP, at, false));
        fake.setShiftKeyDown(false);
    }

    private static void jarMenuChecks(ServerLevel level, ServerPlayer fake, BlockPos at, net.minecraft.world.item.Item fill, String label) {
        useBlock(fake, level, at, false);
        check(label + " opened a container menu (" + fake.containerMenu.getClass().getName() + ")",
                fake.containerMenu.getClass().getName().contains("KeystoneContainerMenu"));
        if (!fake.containerMenu.getClass().getName().contains("KeystoneContainerMenu")) return;
        fake.containerMenu.getSlot(0).set(new ItemStack(fill, 4));
        fake.containerMenu.broadcastChanges();
        check(label + " slot 0 accepted 4 items", fake.containerMenu.getSlot(0).getItem().getCount() == 4);
        Menus1211.closeOffline(fake);
        useBlock(fake, level, at, false);
        check(label + " reopened with persisted slot 0 count=" + fake.containerMenu.getSlot(0).getItem().getCount(),
                fake.containerMenu.getClass().getName().contains("KeystoneContainerMenu")
                        && fake.containerMenu.getSlot(0).getItem().getCount() == 4);
        Menus1211.closeOffline(fake);
    }


    private static void starloomChecks(MinecraftServer server, ServerLevel level, ServerPlayer fake, CommandSourceStack asPlayer) {
        var ksShard = dev.keystone.api.registry.Registries.items().get(dev.keystone.api.Identifier.parse("starloom:star_shard"));
        var ksGlass = dev.keystone.api.registry.Registries.blocks().get(dev.keystone.api.Identifier.parse("starloom:star_glass"));
        check("Starloom item starloom:star_shard (Keystone registry): " + ksShard.map(i -> i.id().toString()).orElse("missing"), ksShard.isPresent());
        check("Starloom block starloom:star_glass light=" + ksGlass.map(b -> b.definition().light()).orElse(-1), ksGlass.isPresent() && ksGlass.get().definition().light() == 10);
        var shard = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("starloom:star_shard"));
        var glass = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("starloom:star_glass"));
        var loom = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("starloom:star_loom"));
        var needle = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("starloom:star_needle"));
        var circlet = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("starloom:star_circlet"));
        check("vanilla registry has starloom shard/glass/loom/needle/circlet", shard != net.minecraft.world.item.Items.AIR && glass != Blocks.AIR && loom != Blocks.AIR && needle != net.minecraft.world.item.Items.AIR && circlet != net.minecraft.world.item.Items.AIR);
        BlockPos at = new BlockPos(0, 204, 0);
        cmd(server, server.createCommandSourceStack(), "setblock 0 204 0 starloom:star_glass");
        check("setblock placed star_glass: " + level.getBlockState(at) + " light=" + level.getBlockState(at).getLightEmission(), level.getBlockState(at).is(glass) && level.getBlockState(at).getLightEmission() == 10);
        int before = fake.getInventory().countItem(shard);
        cmd(server, asPlayer, "starloom");
        check("command /starloom gave 4 Star Shards: " + before + " -> " + fake.getInventory().countItem(shard), fake.getInventory().countItem(shard) == before + 4);
        check("pack keystone/starloom enabled", server.getPackRepository().getSelectedIds().contains("keystone/starloom"));
        BlockPos loomAt = new BlockPos(1, 204, 0);
        level.setBlock(loomAt, Blocks.AIR.defaultBlockState(), 3);
        cmd(server, server.createCommandSourceStack(), "setblock 1 204 0 starloom:star_loom");
        var st = level.getBlockState(loomAt);
        check("star_loom placed unlit light=" + st.getLightEmission(), st.is(loom) && st.getLightEmission() == 0);
        var be = level.getBlockEntity(loomAt);
        check("star_loom has a Keystone block entity", be != null);
        if (be != null && loom instanceof net.minecraft.world.level.block.EntityBlock eb) {
            var ticker = eb.getTicker(level, st, be.getType());
            check("star_loom has a ticker", ticker != null);
            if (ticker != null) {
                int ticks = starloomStat("LOOM_TICKS");
                @SuppressWarnings("unchecked")
                var raw = (net.minecraft.world.level.block.entity.BlockEntityTicker) ticker;
                raw.tick(level, loomAt, level.getBlockState(loomAt), be);
                raw.tick(level, loomAt, level.getBlockState(loomAt), be);
                check("star_loom ticked (LOOM_TICKS " + ticks + " -> " + starloomStat("LOOM_TICKS") + ")", starloomStat("LOOM_TICKS") >= ticks + 2);
            }
        }
        int interacts = starloomStat("BLOCK_INTERACT");
        useBlock(fake, level, loomAt, true);
        st = level.getBlockState(loomAt);
        check("sneak-using star_loom toggles lit light=" + st.getLightEmission() + " state=" + st, st.getLightEmission() == 12);
        check("Starloom BLOCK_INTERACT fired (" + starloomStat("BLOCK_INTERACT") + ")", starloomStat("BLOCK_INTERACT") > interacts);
        int menus = starloomStat("MENU_OPENED");
        jarMenuChecks(level, fake, loomAt, shard, "star_loom");
        check("star_loom MENU_OPENED (" + starloomStat("MENU_OPENED") + ")", starloomStat("MENU_OPENED") > menus);
        int screens = starloomStat("SCREEN_COMMAND");
        cmd(server, fake.createCommandSourceStack(), "starloom screen");
        check(" /starloom screen ran (SCREEN_COMMAND " + starloomStat("SCREEN_COMMAND") + ")", starloomStat("SCREEN_COMMAND") > screens);
        check("star_needle registered", BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:star_needle")));
        check("star_circlet registered", BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:star_circlet")));
        check("star_needle is a SwordItem", needle instanceof net.minecraft.world.item.SwordItem);
        check("star_circlet is an ArmorItem", circlet instanceof net.minecraft.world.item.ArmorItem);
        check("sound starloom:star_chime registered", BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:star_chime")));
        check("effect starloom:starblessed registered", BuiltInRegistries.MOB_EFFECT.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:starblessed")));
        check("particle starloom:star_glint registered", BuiltInRegistries.PARTICLE_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:star_glint")));
        checkRegisteredMob(level, "starloom:star_mite", "starloom:star_mite_spawn_egg", "star_mite");
        check("star_bolt registered", BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("starloom:star_bolt")));
        int starMites = starloomStat("ENTITY_SPAWN");
        cmd(server, fake.createCommandSourceStack(), "starloom mite");
        tickKeystoneEntities(level);
        check(" /starloom mite ran (ENTITY_SPAWN " + starloomStat("ENTITY_SPAWN") + ")", starloomStat("ENTITY_SPAWN") > starMites);
        checkSpawnedMob(level, "starloom:star_mite", 8.0f, "star_mite");
        checkEntityTickData(level, "starloom:star_mite", "starloom:ticks", "star_mite");
        checkEntityTickData(level, "starloom:star_mite", "starloom:ai_ticks", "star_mite custom AI");
        checkCustomModel("starloom:star_mite", 5, "star_mite");
        checkNaturalPresence("starloom:star_mite", "minecraft:plains", true, "star_mite in plains");
        checkNaturalPresence("starloom:star_mite", "minecraft:forest", true, "star_mite in forest");
        checkNaturalPresence("starloom:star_mite", "minecraft:ocean", false, "star_mite not in ocean");
        checkNaturalPresence("starloom:star_mite", null, false, "star_mite skipped without biome");
        checkAimedBolt(server, level, fake, "starloom bolt", "starloom:star_bolt", "star_bolt");

        int weave = starloomStat("WEAVE");
        cmd(server, fake.createCommandSourceStack(), "starloom weave");
        check(" /starloom weave ran (WEAVE " + starloomStat("WEAVE") + ")", starloomStat("WEAVE") > weave);
        var effect = BuiltInRegistries.MOB_EFFECT.getHolder(net.minecraft.resources.ResourceLocation.parse("starloom:starblessed"));
        check("player has starblessed after /starloom weave", effect.isPresent() && fake.hasEffect(effect.get()));
    }

    private static void starloomPyChecks(MinecraftServer server, ServerLevel level, ServerPlayer fake, CommandSourceStack asPlayer) {
        var shard = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("starloompy:star_shard"));
        var glass = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("starloompy:star_glass"));
        var loom = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("starloompy:star_loom"));
        check("vanilla registry has starloompy shard/glass/loom", shard != net.minecraft.world.item.Items.AIR && glass != Blocks.AIR && loom != Blocks.AIR);
        check("Python-registered block starloompy:star_glass light=10",
                dev.keystone.api.registry.Registries.blocks().get(dev.keystone.api.Identifier.parse("starloompy:star_glass")).map(b -> b.definition().light()).orElse(-1) == 10);
        BlockPos at = new BlockPos(0, 206, 0);
        cmd(server, server.createCommandSourceStack(), "setblock 0 206 0 starloompy:star_glass");
        check("setblock placed starloompy star_glass light=" + level.getBlockState(at).getLightEmission(), level.getBlockState(at).is(glass) && level.getBlockState(at).getLightEmission() == 10);
        int before = fake.getInventory().countItem(shard);
        cmd(server, asPlayer, "pystarloo");
        check("command /pystarloo gave 4 Star Shards: " + before + " -> " + fake.getInventory().countItem(shard), fake.getInventory().countItem(shard) == before + 4);
        check("pack keystone/starloompy enabled", server.getPackRepository().getSelectedIds().contains("keystone/starloompy"));
        BlockPos loomAt = new BlockPos(1, 206, 0);
        level.setBlock(loomAt, Blocks.AIR.defaultBlockState(), 3);
        cmd(server, server.createCommandSourceStack(), "setblock 1 206 0 starloompy:star_loom");
        var st = level.getBlockState(loomAt);
        check("starloompy star_loom placed unlit light=" + st.getLightEmission(), st.is(loom) && st.getLightEmission() == 0);
        useBlock(fake, level, loomAt, true);
        st = level.getBlockState(loomAt);
        check("sneak-using starloompy star_loom toggles lit light=" + st.getLightEmission(), st.getLightEmission() == 12);
        jarMenuChecks(level, fake, loomAt, shard, "starloompy star_loom");
        check("sound starloompy:star_chime registered", BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.parse("starloompy:star_chime")));
        check("effect starloompy:starblessed registered", BuiltInRegistries.MOB_EFFECT.containsKey(net.minecraft.resources.ResourceLocation.parse("starloompy:starblessed")));
        check("particle starloompy:star_glint registered", BuiltInRegistries.PARTICLE_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("starloompy:star_glint")));
        checkRegisteredMob(level, "starloompy:star_mite", "starloompy:star_mite_spawn_egg", "starloompy star_mite");
        check("starloompy star_bolt registered", BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("starloompy:star_bolt")));
        cmd(server, fake.createCommandSourceStack(), "pystarloo mite");
        tickKeystoneEntities(level);
        checkSpawnedMob(level, "starloompy:star_mite", 8.0f, "starloompy star_mite");
        checkEntityTickData(level, "starloompy:star_mite", "starloompy:ticks", "starloompy star_mite");
        checkEntityTickData(level, "starloompy:star_mite", "starloompy:ai_ticks", "starloompy custom AI");
        checkCustomModel("starloompy:star_mite", 5, "starloompy star_mite");
        checkNaturalPresence("starloompy:star_mite", "minecraft:plains", true, "starloompy star_mite in plains");
        checkNaturalPresence("starloompy:star_mite", "minecraft:ocean", false, "starloompy star_mite not in ocean");
        checkAimedBolt(server, level, fake, "pystarloo bolt", "starloompy:star_bolt", "starloompy star_bolt");

        cmd(server, fake.createCommandSourceStack(), "pystarloo weave");
        var effect = BuiltInRegistries.MOB_EFFECT.getHolder(net.minecraft.resources.ResourceLocation.parse("starloompy:starblessed"));
        check("player has starloompy starblessed after /pystarloo weave", effect.isPresent() && fake.hasEffect(effect.get()));
    }

    private static int starloomStat(String field) {
        try {
            return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.starloom.StarloomStats", true, SmokeTest.class.getClassLoader()).getField(field).get(null)).get();
        } catch (ReflectiveOperationException e) { return -1; }
    }


    private static void checkRegisteredMob(ServerLevel level, String typeId, String eggId, String label) {
        var type = net.minecraft.resources.ResourceLocation.parse(typeId);
        var egg = net.minecraft.resources.ResourceLocation.parse(eggId);
        check(label + " registered", BuiltInRegistries.ENTITY_TYPE.containsKey(type));
        check(label + " spawn egg registered", BuiltInRegistries.ITEM.containsKey(egg)
                && BuiltInRegistries.ITEM.get(egg) != net.minecraft.world.item.Items.AIR);
        check(label + " type is in the vanilla registry", BuiltInRegistries.ENTITY_TYPE.get(type) != null);
    }


    private static void checkNaturalPresence(String typeId, String biome, boolean expected, String label) {
        var vanilla = BuiltInRegistries.ENTITY_TYPE.get(rl(typeId));
        dev.keystone.api.Identifier biomeId = biome == null ? null : dev.keystone.api.Identifier.parse(biome);
        var list = Entities1211.withNatural(net.minecraft.util.random.WeightedRandomList.create(), net.minecraft.world.entity.MobCategory.CREATURE, biomeId);
        boolean present = false;
        for (var w : list.unwrap()) {
            if (w.type == vanilla) { present = true; break; }
        }
        check(label + " natural spawn present=" + present + " (expected " + expected + ")", present == expected);
    }

    private static void checkCustomModel(String typeId, int minParts, String label) {
        var d = Entities1211.DEFINITIONS.get(dev.keystone.api.Identifier.parse(typeId));
        int parts = d != null && d.model() != null ? d.model().parts().size() : 0;
        check(label + " has a custom model (" + parts + " parts)", d != null && d.model() != null && parts >= minParts);
    }

    private static void checkAimedBolt(MinecraftServer server, ServerLevel level, ServerPlayer fake, String command, String typeId, String label) {
        fake.setYRot(90f);
        fake.setXRot(-15f);
        cmd(server, fake.createCommandSourceStack(), command);
        checkSpawned(level, typeId, label);
        var bolt = findByType(level, typeId);
        if (bolt == null) {
            check(label + " present for aim check", false);
            return;
        }
        var v = bolt.getDeltaMovement();
        double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
        check(label + " has launch speed horiz=" + horiz + " y=" + v.y, horiz > 0.2);
        check(label + " flies west from yaw 90 (vx=" + v.x + ", vz=" + v.z + ")", Math.abs(v.x) > Math.abs(v.z) && v.x < 0);
    }

    private static void checkVanillaSpawnEvents(MinecraftServer server, ServerLevel level) {
        int[] pigs = {0};
        int[] snowballs = {0};
        dev.keystone.api.event.Subscription sub = Hooks.EVENTS.on(dev.keystone.api.event.EntityEvents.SPAWN, ev -> {
            String id = ev.entity().typeId().toString();
            if ("minecraft:pig".equals(id)) pigs[0]++;
            if ("minecraft:snowball".equals(id)) snowballs[0]++;
        });
        cmd(server, server.createCommandSourceStack(), "summon minecraft:pig 0 201 0");
        cmd(server, server.createCommandSourceStack(), "summon minecraft:snowball 0 202 0");
        check("EntityEvents.SPAWN fired for a vanilla pig (" + pigs[0] + ")", pigs[0] > 0);
        check("EntityEvents.SPAWN fired for a snowball (" + snowballs[0] + ")", snowballs[0] > 0);
        if (sub != null) sub.unsubscribe();
    }

    private static void checkNoDataFixerWarning() {
        try {
            java.nio.file.Path log = java.nio.file.Path.of("logs/latest.log");
            if (!java.nio.file.Files.isRegularFile(log)) {
                check("latest.log present to confirm the data-fixer warning is quiet", false);
                return;
            }
            boolean bad = false;
            String sample = "";
            for (String line : java.nio.file.Files.readAllLines(log)) {
                if (line.contains("No data fixer registered")) { bad = true; sample = line.trim(); break; }
            }
            check("no 'No data fixer registered' in latest.log" + (bad ? " (" + sample + ")" : ""), !bad);
        } catch (Exception e) {
            check("could read latest.log for data-fixer warning: " + e, false);
        }
    }

    private static net.minecraft.resources.ResourceLocation rl(String id) {
        return net.minecraft.resources.ResourceLocation.parse(id);
    }

    private static boolean forcedSpawnChunk;

    /**
     * Makes sure entities summoned at chunk 0,0 are listed. A fresh world has that chunk loaded for entities; a reused world whose spawn
     * point moved away does not, so 0,0 is force-loaded for the run and the chunk source's main-thread tasks run until it is ready.
     */
    private static void ensureEntitiesLoaded(ServerLevel level) {
        level.setChunkForced(0, 0, true);
        forcedSpawnChunk = true;
        for (int i = 0; i < 100; i++) {
            level.getChunkSource().getChunk(0, 0, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
            while (level.getChunkSource().pollTask()) { }
            try { Thread.sleep(5); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
    }

    private static void tickKeystoneEntities(ServerLevel level) {
        java.util.List<net.minecraft.world.entity.Entity> all = new java.util.ArrayList<>();
        for (var e : level.getAllEntities()) if (e != null) all.add(e);
        for (var e : all) {
            var k = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
            if (k != null && (k.toString().endsWith("_mite") || k.toString().endsWith("_bolt"))) e.tick();
        }
    }

    private static net.minecraft.world.entity.Entity findByType(ServerLevel level, String typeId) {
        java.util.List<net.minecraft.world.entity.Entity> all = new java.util.ArrayList<>();
        for (var e : level.getAllEntities()) if (e != null) all.add(e);
        for (var e : all) {
            var k = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
            if (k != null && k.toString().equals(typeId)) return e;
        }
        return null;
    }

    private static void checkSpawnedMob(ServerLevel level, String typeId, float expectedHealth, String label) {
        var e = findByType(level, typeId);
        check(label + " is in the world", e != null);
        if (e instanceof net.minecraft.world.entity.LivingEntity le) {
            check(label + " max health is " + le.getMaxHealth() + " (want " + expectedHealth + ")", Math.abs(le.getMaxHealth() - expectedHealth) < 0.01f);
        }
    }

    private static void checkSpawned(ServerLevel level, String typeId, String label) {
        check(label + " is in the world", findByType(level, typeId) != null);
    }

    private static void checkEntityTickData(ServerLevel level, String typeId, String dataKey, String label) {
        var e = findByType(level, typeId);
        if (e == null) {
            check(label + " present for tick data", false);
            return;
        }
        int ticks = ((KeystoneDataHolder) e).keystone$data().getInt(dataKey, 0);
        check(label + " on_tick wrote " + dataKey + "=" + ticks, ticks >= 1);
    }


    static int glowStatPublic(String f) { return glowStat(f); }
    static boolean hasModPublic(String id) { return hasMod(id); }
    static void cmdPublic(MinecraftServer server, CommandSourceStack src, String c) { cmd(server, src, c); }

    private static int glowStat(String field) {
        try {
            return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.glowberries.GlowStats", true, SmokeTest.class.getClassLoader()).getField(field).get(null)).get();
        } catch (ReflectiveOperationException e) { return -1; }
    }

    private static boolean hasMod(String id) {
        return KeystoneLoader.mods().stream().anyMatch(c -> c.manifest().id().equals(id));
    }

    private static void cmd(MinecraftServer server, CommandSourceStack src, String c) {
        KeystoneLoader.log("SMOKE console> /" + c);
        server.getCommands().performPrefixedCommand(src, c);
    }

    private static void pythonJarChecks(ServerLevel level, ServerPlayer fake) {
        var jar = ResourceLocation.parse("pythonberries:python_jar");
        var jarBlock = BuiltInRegistries.BLOCK.get(jar);
        check("vanilla registry has pythonberries:python_jar", BuiltInRegistries.BLOCK.containsKey(jar));
        BlockPos at = new BlockPos(1, 202, 0);
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        cmd(level.getServer(), level.getServer().createCommandSourceStack(), "setblock 1 202 0 pythonberries:python_jar");
        var st = level.getBlockState(at);
        check("python_jar placed unlit light=" + st.getLightEmission(), st.is(jarBlock) && st.getLightEmission() == 0);
        check("python_jar has a block entity", level.getBlockEntity(at) != null);
        useBlock(fake, level, at, true);
        st = level.getBlockState(at);
        check("python_jar sneak-use toggled lit light=" + st.getLightEmission(), st.getLightEmission() == 12);
        var pyPie = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_pie"));
        jarMenuChecks(level, fake, at, pyPie, "python_jar");
    }

    private static void stage1Checks(MinecraftServer server, ServerLevel level, ServerPlayer fake, net.minecraft.world.item.Item pieItem) {
        var jar = ResourceLocation.parse("glowberries:glow_jar");
        var jarBlock = BuiltInRegistries.BLOCK.get(jar);
        check("BuiltInRegistries.BLOCK glowberries:glow_jar light=" + jarBlock.defaultBlockState().getLightEmission(),
                BuiltInRegistries.BLOCK.containsKey(jar) && jarBlock.defaultBlockState().getLightEmission() == 0);
        check("block entity type glowberries:glow_jar registered", BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(jar));
        BlockPos at = new BlockPos(1, 200, 0);
        level.getChunk(1, 0);
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        cmd(server, server.createCommandSourceStack(), "setblock 1 200 0 glowberries:glow_jar");
        var st = level.getBlockState(at);
        check("setblock placed unlit glow_jar light=" + st.getLightEmission() + " state=" + st, st.is(jarBlock) && st.getLightEmission() == 0);
        var be = level.getBlockEntity(at);
        check("glow_jar has a Keystone block entity", be != null);
        if (be != null && jarBlock instanceof net.minecraft.world.level.block.EntityBlock eb) {
            var ticker = eb.getTicker(level, st, be.getType());
            check("glow_jar has a ticker", ticker != null);
            if (ticker != null) {
                int before = glowStat("JAR_TICKS");
                @SuppressWarnings("unchecked")
                var raw = (net.minecraft.world.level.block.entity.BlockEntityTicker) ticker;
                raw.tick(level, at, level.getBlockState(at), be);
                raw.tick(level, at, level.getBlockState(at), be);
                check("glow_jar ticked (JAR_TICKS " + before + " -> " + glowStat("JAR_TICKS") + ")",
                        glowStat("JAR_TICKS") >= before + 2);
            }
        }
        check("menu type glowberries:glow_jar registered", BuiltInRegistries.MENU.containsKey(jar));
        int interacts = glowStat("BLOCK_INTERACT");
        useBlock(fake, level, at, true);
        st = level.getBlockState(at);
        check("sneak-using glow_jar toggles lit light=" + st.getLightEmission() + " state=" + st, st.getLightEmission() == 12);
        check("BLOCK_INTERACT fired (" + glowStat("BLOCK_INTERACT") + ")", glowStat("BLOCK_INTERACT") > interacts);
        int menus = glowStat("MENU_OPENED");
        jarMenuChecks(level, fake, at, pieItem, "glow_jar");
        check("glow_jar MENU_OPENED (" + glowStat("MENU_OPENED") + ")", glowStat("MENU_OPENED") > menus);
        int screens = glowStat("SCREEN_COMMAND");
        cmd(server, fake.createCommandSourceStack(), "glow screen");
        check(" /glow screen ran (SCREEN_COMMAND " + glowStat("SCREEN_COMMAND") + ")", glowStat("SCREEN_COMMAND") > screens);

        var bladeId = net.minecraft.resources.ResourceLocation.parse("glowberries:glow_blade");
        var capId = net.minecraft.resources.ResourceLocation.parse("glowberries:glow_cap");
        var chimeId = net.minecraft.resources.ResourceLocation.parse("glowberries:glow_chime");
        var boostId = net.minecraft.resources.ResourceLocation.parse("glowberries:glow_boost");
        var blade = BuiltInRegistries.ITEM.get(bladeId);
        var cap = BuiltInRegistries.ITEM.get(capId);
        check("glow_blade registered", BuiltInRegistries.ITEM.containsKey(bladeId) && blade != null);
        check("glow_blade is a SwordItem", blade instanceof net.minecraft.world.item.SwordItem);
        check("glow_cap registered", BuiltInRegistries.ITEM.containsKey(capId) && cap != null);
        check("glow_cap is an ArmorItem", cap instanceof net.minecraft.world.item.ArmorItem);
        check("sound glowberries:glow_chime registered", BuiltInRegistries.SOUND_EVENT.containsKey(chimeId));
        check("effect glowberries:glow_boost registered", BuiltInRegistries.MOB_EFFECT.containsKey(boostId));
        check("particle glowberries:glow_spark registered", BuiltInRegistries.PARTICLE_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("glowberries:glow_spark")));
        checkRegisteredMob(level, "glowberries:glow_mite", "glowberries:glow_mite_spawn_egg", "glow_mite");
        int mites = glowStat("ENTITY_SPAWN");
        cmd(server, fake.createCommandSourceStack(), "glow mite");
        tickKeystoneEntities(level);
        check(" /glow mite ran (ENTITY_SPAWN " + glowStat("ENTITY_SPAWN") + ")", glowStat("ENTITY_SPAWN") > mites);
        checkSpawnedMob(level, "glowberries:glow_mite", 8.0f, "glow_mite");
        checkEntityTickData(level, "glowberries:glow_mite", "glowberries:ticks", "glow_mite");
        checkEntityTickData(level, "glowberries:glow_mite", "glowberries:ai_ticks", "glow_mite custom AI");
        checkNaturalPresence("glowberries:glow_mite", null, true, "glow_mite unfiltered");
        checkNaturalPresence("glowberries:glow_mite", "minecraft:ocean", true, "glow_mite in ocean");

        int fx = glowStat("FX");
        cmd(server, fake.createCommandSourceStack(), "glow fx");
        check(" /glow fx ran (FX " + glowStat("FX") + ")", glowStat("FX") > fx);
        var boost = BuiltInRegistries.MOB_EFFECT.getHolder(boostId);
        check("player has glow_boost after /glow fx", boost.isPresent() && fake.hasEffect(boost.get()));
        if (hasMod("pythonberries")) {
            check("python_fang registered", BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_fang")));
            check("python_hood registered", BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_hood")));
            check("sound pythonberries:python_hiss registered", BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_hiss")));
            check("effect pythonberries:python_rush registered", BuiltInRegistries.MOB_EFFECT.containsKey(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_rush")));
            check("particle pythonberries:python_spark registered", BuiltInRegistries.PARTICLE_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_spark")));
            checkRegisteredMob(level, "pythonberries:python_mite", "pythonberries:python_mite_spawn_egg", "python_mite");
            cmd(server, fake.createCommandSourceStack(), "pyberries mite");
            tickKeystoneEntities(level);
            checkSpawnedMob(level, "pythonberries:python_mite", 8.0f, "python_mite");
            checkEntityTickData(level, "pythonberries:python_mite", "pythonberries:ticks", "python_mite");
            checkEntityTickData(level, "pythonberries:python_mite", "pythonberries:ai_ticks", "python_mite custom AI");
            checkNaturalPresence("pythonberries:python_mite", "minecraft:ocean", true, "python_mite in ocean");

            cmd(server, fake.createCommandSourceStack(), "pyberries fx");
            var rush = BuiltInRegistries.MOB_EFFECT.getHolder(net.minecraft.resources.ResourceLocation.parse("pythonberries:python_rush"));
            check("player has python_rush after /pyberries fx", rush.isPresent() && fake.hasEffect(rush.get()));
        }
        int uses = glowStat("USE_ITEM");
        fake.gameMode.useItem(fake, level, new ItemStack(pieItem), net.minecraft.world.InteractionHand.MAIN_HAND);
        check("USE_ITEM fired (" + glowStat("USE_ITEM") + ")", glowStat("USE_ITEM") > uses);
        int dmg = glowStat("DAMAGE");
        var victim = net.minecraft.world.entity.EntityType.COW.spawn(level, at.offset(2, 0, 0), net.minecraft.world.entity.MobSpawnType.COMMAND);
        check("spawned a cow to test DAMAGE", victim != null);
        if (victim != null) {
            victim.hurt(level.damageSources().generic(), 1.0f);
            victim.discard();
        }
        check("DAMAGE fired (" + glowStat("DAMAGE") + ")", glowStat("DAMAGE") > dmg);
        level.tickChunk(level.getChunk(0, 0), 1);
        check("CHUNK_LOAD fired (" + glowStat("CHUNK_LOAD") + ")", glowStat("CHUNK_LOAD") > 0);
    }

    private static void savedDataChecks(MinecraftServer server, ServerLevel level, ServerPlayer fake) {
        var world = new Wrappers.WorldW(level).data();
        world.putInt("keystone:smoke_i", 42);
        world.putString("keystone:smoke_s", "ok");
        world.putBoolean("keystone:smoke_b", true);
        WorldData.save(level);
        java.nio.file.Path file = WorldData.file(level);
        check("world data file written (" + file + ")", file != null && java.nio.file.Files.exists(file));
        var reloaded = WorldData.reloadFromDisk(level);
        check("world data survived disk reload (i=" + reloaded.getInt("keystone:smoke_i", 0) + ", s=" + reloaded.getString("keystone:smoke_s", "") + ")",
                reloaded.getInt("keystone:smoke_i", 0) == 42 && "ok".equals(reloaded.getString("keystone:smoke_s", "")) && reloaded.getBoolean("keystone:smoke_b", false));

        checkEntityDataRoundTrip(level, fake, "player");
        var mite = findByType(level, "glowberries:glow_mite");
        if (mite != null) checkEntityDataRoundTrip(level, mite, "glow_mite");
        else check("glow_mite present for entity data test", false);
        checkVanillaSpawnEvents(server, level);
        checkNoDataFixerWarning();

        var entry = dev.keystone.loader.config.ConfigRegistry.get("glowberries");
        check("glowberries config is registered", entry != null);
        check("glowberries config is marked for client sync", entry != null && entry.spec.isSynced());
        if (entry != null) {
            dev.keystone.api.config.ConfigSpec.Key<Integer> pies = null;
            for (var k : entry.spec.keys()) if (k.path().equals("glow_command_pies") && k.type() == Integer.class) {
                @SuppressWarnings("unchecked") dev.keystone.api.config.ConfigSpec.Key<Integer> kk = (dev.keystone.api.config.ConfigSpec.Key<Integer>) k;
                pies = kk;
            }
            if (pies != null) {
                int was = entry.file.get(pies);
                int next = was == 2 ? 3 : 2;
                entry.file.set(pies, next);
                check("config set writes the new value", entry.file.get(pies) == next);
                entry.file.reload();
                check("config reload keeps the saved value", entry.file.get(pies) == next);
                entry.file.set(pies, was);
                boolean rejected = false;
                try { entry.file.set(pies, 0); } catch (IllegalArgumentException ex) { rejected = true; }
                check("config integer rejects out of range", rejected);
            }
        }
    }

    private static void checkEntityDataRoundTrip(ServerLevel level, net.minecraft.world.entity.Entity entity, String label) {
        var data = ((KeystoneDataHolder) entity).keystone$data();
        data.putInt("keystone:smoke", 11);
        data.putString("keystone:smoke_s", "ent");
        data.putBoolean("keystone:smoke_b", true);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        entity.saveWithoutId(tag);
        check(label + " NBT contains KeystoneData", tag.contains("KeystoneData"));
        data.clear();
        check(label + " data cleared before reload", data.getInt("keystone:smoke", 0) == 0);
        entity.load(tag);
        var loaded = ((KeystoneDataHolder) entity).keystone$data();
        check(label + " data survived NBT round-trip",
                loaded.getInt("keystone:smoke", 0) == 11 && "ent".equals(loaded.getString("keystone:smoke_s", "")) && loaded.getBoolean("keystone:smoke_b", false));
    }

}
