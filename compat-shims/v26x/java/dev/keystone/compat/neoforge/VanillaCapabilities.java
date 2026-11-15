package dev.keystone.compat.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

/**
 * The item capabilities NeoForge gives vanilla blocks and entities, answered when no mod registered a provider:
 * containers (double chests joined, sided containers per face, composter-style holders) and player inventories.
 */
public final class VanillaCapabilities {
    private VanillaCapabilities() {}

    public static Object block(BlockCapability<?, ?> cap, Level level, BlockPos pos, BlockState state, BlockEntity be, Object ctx) {
        if (cap != Capabilities.Item.BLOCK) return null;
        Direction side = ctx instanceof Direction d ? d : null;
        if (state.getBlock() instanceof WorldlyContainerHolder h) {
            WorldlyContainer c = h.getContainer(state, level, pos);
            return side != null ? new WorldlyContainerWrapper(c, side) : VanillaContainerWrapper.ofUncached(c);
        }
        if (!(be instanceof Container c)) return null;
        if (state.getBlock() instanceof ChestBlock chest) {
            Container joined = ChestBlock.getContainer(chest, state, level, pos, true);
            if (joined != null) c = joined;
        }
        if (c instanceof WorldlyContainer w && side != null) return new WorldlyContainerWrapper(w, side);
        return VanillaContainerWrapper.of(c);
    }

    public static Object entity(EntityCapability<?, ?> cap, Entity e, Object ctx) {
        if (cap == Capabilities.Item.ENTITY || cap == Capabilities.Item.ENTITY_AUTOMATION) {
            if (e instanceof Player p) return cap == Capabilities.Item.ENTITY ? PlayerInventoryWrapper.of(p) : null;
            if (e instanceof ContainerEntity c) return VanillaContainerWrapper.of(c);
        }
        return null;
    }
}
