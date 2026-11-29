package dev.keystone.compat.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/** Hopper transfer through NeoForge item handlers (1.21.1). Null: no handler there, so vanilla behaviour applies. */
public final class HopperBridge {
    private HopperBridge() {}

    public static Boolean insert(Level level, BlockPos target, Direction side, Container hopper) {
        IItemHandler h = Capabilities.ItemHandler.BLOCK.getCapability(level, target, null, null, side);
        if (h == null) return null;
        for (int i = 0; i < hopper.getContainerSize(); i++) {
            ItemStack s = hopper.getItem(i);
            if (s.isEmpty()) continue;
            ItemStack one = s.copyWithCount(1);
            for (int j = 0; j < h.getSlots(); j++) {
                if (h.insertItem(j, one, true).isEmpty()) {
                    h.insertItem(j, one, false);
                    hopper.removeItem(i, 1);
                    hopper.setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    public static Boolean extract(Level level, BlockPos source, Direction side, Container hopper) {
        IItemHandler h = Capabilities.ItemHandler.BLOCK.getCapability(level, source, null, null, side);
        if (h == null) return null;
        for (int j = 0; j < h.getSlots(); j++) {
            ItemStack can = h.extractItem(j, 1, true);
            if (can.isEmpty()) continue;
            ItemStack rest = HopperBlockEntity.addItem(null, hopper, can.copy(), null);
            if (rest.isEmpty()) {
                h.extractItem(j, 1, false);
                hopper.setChanged();
                return true;
            }
        }
        return false;
    }
}
