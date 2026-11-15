package dev.keystone.compat.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Hopper transfer through NeoForge item resource handlers (26.x). Null: no handler there, so vanilla behaviour applies.
 * A mod handler that throws (a bug, or a NeoForge member Keystone lacks) must not crash the server: hoppers tick as
 * soon as the world loads, so one bad handler would crash every launch. The transfer is skipped instead (nothing
 * moves) and the failure is logged once per position.
 */
public final class HopperBridge {
    private HopperBridge() {}
    private static final java.util.Set<String> REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static Boolean insert(Level level, BlockPos target, Direction side, Container hopper) {
        try {
            ResourceHandler<ItemResource> to = Capabilities.Item.BLOCK.getCapability(level, target, null, null, side);
            return to == null ? null : moveOne(VanillaContainerWrapper.of(hopper), to);
        } catch (RuntimeException | LinkageError | StackOverflowError e) { return failed(level, target, "insert into", e); }
    }

    public static Boolean extract(Level level, BlockPos source, Direction side, Container hopper) {
        try {
            ResourceHandler<ItemResource> from = Capabilities.Item.BLOCK.getCapability(level, source, null, null, side);
            return from == null ? null : moveOne(from, VanillaContainerWrapper.of(hopper));
        } catch (RuntimeException | LinkageError | StackOverflowError e) { return failed(level, source, "extract from", e); }
    }

    /** @return whether a hopper transfer with the block at {@code pos} failed and was skipped */
    public static boolean failedAt(Level level, BlockPos pos) { return REPORTED.contains(level.dimension() + "@" + pos.asLong()); }

    private static Boolean failed(Level level, BlockPos pos, String what, Throwable e) {
        String key = level.dimension() + "@" + pos.asLong();
        if (REPORTED.size() < 1000 && REPORTED.add(key)) {
            dev.keystone.loader.KeystoneLoader.logError("hopper " + what + " " + level.getBlockState(pos).getBlock() + " at " + pos.toShortString() + " failed, skipping hopper transfers there: " + e);
            java.io.StringWriter w = new java.io.StringWriter(); e.printStackTrace(new java.io.PrintWriter(w));
            dev.keystone.loader.KeystoneLoader.logError(w.toString());
        }
        return Boolean.FALSE;
    }

    private static boolean moveOne(ResourceHandler<ItemResource> from, ResourceHandler<ItemResource> to) {
        try (Transaction tx = Transaction.openRoot()) {
            if (ResourceHandlerUtil.moveStacking(from, to, r -> true, 1, tx) == 1) { tx.commit(); return true; }
        }
        return false;
    }
}
