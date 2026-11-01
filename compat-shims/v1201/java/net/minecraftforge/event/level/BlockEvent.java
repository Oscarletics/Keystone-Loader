package net.minecraftforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.*;
public class BlockEvent extends Event {
    private final LevelAccessor level; private final BlockPos pos; private final BlockState state;
    public BlockEvent(LevelAccessor l, BlockPos p, BlockState s) { level = l; pos = p; state = s; }
    public LevelAccessor getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    @Cancelable public static class BreakEvent extends BlockEvent {
        private final Player player; private int exp;
        public BreakEvent(Level l, BlockPos p, BlockState s, Player pl) { super(l, p, s); player = pl; }
        public Player getPlayer() { return player; }
        public int getExpToDrop() { return exp; } public void setExpToDrop(int e) { exp = e; }
    }
    /** Fired after placement; Keystone cannot undo a canceled placement yet. */
    @Cancelable public static class EntityPlaceEvent extends BlockEvent {
        private final Entity entity;
        public EntityPlaceEvent(LevelAccessor l, BlockPos p, BlockState s, Entity e) { super(l, p, s); entity = e; }
        public Entity getEntity() { return entity; }
        public BlockState getPlacedBlock() { return getState(); }
    }
}
