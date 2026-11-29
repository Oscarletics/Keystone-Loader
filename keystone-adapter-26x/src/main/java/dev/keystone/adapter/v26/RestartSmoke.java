package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Smoke test across a real server restart (two processes): {@code -Pkeystone.smokePhase=prepare} builds mod block
 * entities with hoppers in a force-loaded chunk and saves the world; {@code -Pkeystone.smokePhase=verify} starts the
 * saved world in a new process, lets it tick normally, then checks the hoppers moved items. This covers what an
 * in-process reload does not: chunks loaded from disk at startup, NeoForge's onLoad on them, saved mod data
 * (Sophisticated Backpacks' backpack_storage.dat) and hoppers ticking a mod block entity on the first ticks of a launch.
 * {@code -Pkeystone.smokePhase=soak} only lets an existing world tick (e.g. one that used to crash on launch).
 */
final class RestartSmoke {
    private RestartSmoke() {}
    static final int VERIFY_AFTER_TICKS = 120;
    private static final BlockPos SB = new BlockPos(36, 200, 36), SB_BARE = new BlockPos(40, 200, 36), TB = new BlockPos(44, 200, 36);

    static String phase() { return System.getProperty("keystone.smokePhase", ""); }

    static void prepare(MinecraftServer server) {
        ServerLevel level = server.overworld();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 32 32 47 47");
        Identifier sb = Identifier.parse("sophisticatedbackpacks:backpack"), tb = Identifier.parse("travelersbackpack:standard");
        if (BuiltInRegistries.BLOCK.containsKey(sb)) {
            try {
                place(level, SB, sb);
                var be = level.getBlockEntity(SB);
                be.getClass().getMethod("setBackpack", ItemStack.class).invoke(be, new ItemStack(BuiltInRegistries.ITEM.getValue(sb)));
                ResourceHandler<ItemResource> inv = Capabilities.Item.BLOCK.getCapability(level, SB, null, null, Direction.UP);
                int put = 0;
                if (inv != null) try (Transaction tx = Transaction.openRoot()) { put = ResourceHandlerUtil.insertStacking(inv, ItemResource.of(Items.DIRT), 3, tx); tx.commit(); }
                SmokeTest.check("restart prepare: 3 dirt stored in sophisticatedbackpacks:backpack (gets a storage uuid): " + put, put == 3);
                hoppers(level, SB, 4);
                place(level, SB_BARE, sb); // plain setblock: no backpack item, so Sophisticated Backpacks exposes an empty handler
                hoppers(level, SB_BARE, 2);
            } catch (Throwable t) { SmokeTest.check("restart prepare: sophisticatedbackpacks setup: " + cause(t), false); }
        }
        if (BuiltInRegistries.BLOCK.containsKey(tb)) {
            try {
                place(level, TB, tb);
                // backpack contents (ItemContainerContents; reading them used to throw NoSuchMethodError getSlots)
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "data modify block " + TB.getX() + " " + TB.getY() + " " + TB.getZ()
                        + " Backpack.components.\"travelersbackpack:backpack_container\" set value [{slot:0,item:{id:\"minecraft:diamond\",count:7}}]");
                level.setBlock(TB.above(), Blocks.HOPPER.defaultBlockState(), 3);
                hopper(level, TB.above()).setItem(0, new ItemStack(Items.COBBLESTONE, 2)); // no hopper below: the contents stay to be checked
            }
            catch (Throwable t) { SmokeTest.check("restart prepare: travelersbackpack setup: " + cause(t), false); }
        }
        KeystoneLoader.log("SMOKE restart prepare done: run again with -Pkeystone.smokePhase=verify");
    }

    static void verify(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (BuiltInRegistries.BLOCK.containsKey(Identifier.parse("sophisticatedbackpacks:backpack"))) {
            int[] c = contents(level, SB);
            HopperBlockEntity top = hopper(level, SB.above()), below = hopper(level, SB.below());
            int topLeft = count(top, null), belowCobble = count(below, Items.COBBLESTONE), belowDirt = count(below, Items.DIRT);
            SmokeTest.check("after restart: hopper -> sophisticatedbackpacks:backpack: hopper above holds " + topLeft + " (want 0), backpack cobblestone " + c[0], top != null && topLeft == 0);
            SmokeTest.check("after restart: sophisticatedbackpacks:backpack -> hopper below pulled " + (belowCobble + belowDirt) + " item(s)", belowCobble + belowDirt >= 1);
            SmokeTest.check("after restart: no items lost or duplicated: cobblestone " + c[0] + "+" + belowCobble + " (want 4), dirt " + c[1] + "+" + belowDirt + " (want 3)",
                    c[0] + belowCobble == 4 && c[1] + belowDirt == 3);
            int bareTop = count(hopper(level, SB_BARE.above()), null), bareIn = contents(level, SB_BARE)[0], bareBelow = count(hopper(level, SB_BARE.below()), Items.COBBLESTONE);
            SmokeTest.check("after restart: plain-setblock sophisticatedbackpacks:backpack (no storage uuid) passes hopper items: above " + bareTop + " (want 0), inside " + bareIn + " + below " + bareBelow + " (want 2)",
                    bareTop == 0 && bareIn + bareBelow == 2);
        }
        if (BuiltInRegistries.BLOCK.containsKey(Identifier.parse("travelersbackpack:standard"))) {
            HopperBlockEntity top = hopper(level, TB.above());
            boolean failed = dev.keystone.compat.neoforge.HopperBridge.failedAt(level, TB);
            String saved = level.getBlockEntity(TB) == null ? "" : level.getBlockEntity(TB).saveWithFullMetadata(level.registryAccess()).toString();
            boolean kept = saved.contains("minecraft:diamond"), got = saved.contains("minecraft:cobblestone");
            SmokeTest.check("after restart: hopper -> filled travelersbackpack:standard: hopper above holds " + count(top, null) + " of 2, diamonds kept " + kept + ", cobblestone stored " + got + ", handler failure " + failed,
                    top != null && !failed && kept && got && count(top, null) == 0);
        }
        KeystoneLoader.log("SMOKE result (after restart): " + (SmokeTest.failures == 0 ? "ALL PASSED" : SmokeTest.failures + " FAILURE(S)"));
    }

    private static void place(ServerLevel level, BlockPos p, Identifier block) {
        level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(p, BuiltInRegistries.BLOCK.getValue(block).defaultBlockState(), 3);
    }

    /** A hopper above with {@code cobble} cobblestone (feeds the block) and an empty one below (pulls from it). */
    private static void hoppers(ServerLevel level, BlockPos p, int cobble) {
        level.setBlock(p.above(), Blocks.HOPPER.defaultBlockState(), 3);
        level.setBlock(p.below(), Blocks.HOPPER.defaultBlockState(), 3);
        level.setBlock(p.below(2), Blocks.STONE.defaultBlockState(), 3);
        hopper(level, p.above()).setItem(0, new ItemStack(Items.COBBLESTONE, cobble));
    }

    private static HopperBlockEntity hopper(ServerLevel level, BlockPos p) { return level.getBlockEntity(p) instanceof HopperBlockEntity h ? h : null; }

    private static int count(HopperBlockEntity h, Item item) {
        if (h == null) return -1;
        int n = 0;
        for (int i = 0; i < h.getContainerSize(); i++) { ItemStack s = h.getItem(i); if (item == null || s.is(item)) n += s.getCount(); }
        return n;
    }

    /** @return {cobblestone, dirt} in the block's item capability */
    private static int[] contents(ServerLevel level, BlockPos p) {
        int[] r = new int[2];
        ResourceHandler<ItemResource> inv = Capabilities.Item.BLOCK.getCapability(level, p, null, null, Direction.UP);
        if (inv != null) for (int i = 0; i < inv.size(); i++) {
            if (inv.getResource(i).is(Items.COBBLESTONE)) r[0] += inv.getAmountAsInt(i);
            if (inv.getResource(i).is(Items.DIRT)) r[1] += inv.getAmountAsInt(i);
        }
        return r;
    }

    private static String cause(Throwable t) {
        if (t instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null) t = ite.getCause();
        KeystoneLoader.logError("restart smoke: " + t);
        return t.toString();
    }
}
