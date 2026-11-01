package net.neoforged.neoforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.*;
public abstract class BlockEvent extends Event {
    private final LevelAccessor level; private final BlockPos pos; private final BlockState state;
    protected BlockEvent(LevelAccessor l, BlockPos p, BlockState s) { level = l; pos = p; state = s; }
    public LevelAccessor getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    public static class BreakEvent extends BlockEvent implements ICancellableEvent {
        private final Player player;
        public BreakEvent(LevelAccessor l, BlockPos p, BlockState s, Player pl) { super(l, p, s); player = pl; }
        public Player getPlayer() { return player; }
    }
    /** Fired after placement; Keystone cannot undo a canceled placement yet. */
    public static class EntityPlaceEvent extends BlockEvent implements ICancellableEvent {
        private final Entity entity;
        public EntityPlaceEvent(LevelAccessor l, BlockPos p, BlockState s, Entity e) { super(l, p, s); entity = e; }
        public Entity getEntity() { return entity; }
        public BlockState getPlacedBlock() { return getState(); }
    }
}
