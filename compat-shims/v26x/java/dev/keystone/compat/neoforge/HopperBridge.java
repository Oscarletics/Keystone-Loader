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

/** Hopper transfer through NeoForge item resource handlers (26.x). Null: no handler there, so vanilla behaviour applies. */
public final class HopperBridge {
    private HopperBridge() {}

    public static Boolean insert(Level level, BlockPos target, Direction side, Container hopper) {
        ResourceHandler<ItemResource> to = Capabilities.Item.BLOCK.getCapability(level, target, null, null, side);
        return to == null ? null : moveOne(VanillaContainerWrapper.of(hopper), to);
    }

    public static Boolean extract(Level level, BlockPos source, Direction side, Container hopper) {
        ResourceHandler<ItemResource> from = Capabilities.Item.BLOCK.getCapability(level, source, null, null, side);
        return from == null ? null : moveOne(from, VanillaContainerWrapper.of(hopper));
    }

    private static boolean moveOne(ResourceHandler<ItemResource> from, ResourceHandler<ItemResource> to) {
        try (Transaction tx = Transaction.openRoot()) {
            if (ResourceHandlerUtil.moveStacking(from, to, r -> true, 1, tx) == 1) { tx.commit(); return true; }
        }
        return false;
    }
}
