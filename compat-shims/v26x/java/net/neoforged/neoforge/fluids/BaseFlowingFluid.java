package net.neoforged.neoforge.fluids;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.SoundActions;

/** A modded flowing fluid (source + flowing form) described by {@link Properties}. Keystone's implementation. */
public abstract class BaseFlowingFluid extends FlowingFluid {
    private final Supplier<? extends FluidType> fluidType;
    private final Supplier<? extends Fluid> flowing, still;
    private final Supplier<? extends Item> bucket;
    private final Supplier<? extends LiquidBlock> block;
    private final int slopeFindDistance, levelDecreasePerBlock, tickRate;
    private final float explosionResistance;

    protected BaseFlowingFluid(Properties p) {
        fluidType = p.fluidType; still = p.still; flowing = p.flowing; bucket = p.bucket; block = p.block;
        slopeFindDistance = p.slopeFindDistance; levelDecreasePerBlock = p.levelDecreasePerBlock;
        explosionResistance = p.explosionResistance; tickRate = p.tickRate;
    }

    public FluidType getFluidType() { return fluidType.get(); }
    @Override public Fluid getFlowing() { return flowing.get(); }
    @Override public Fluid getSource() { return still.get(); }
    @Override protected boolean canConvertToSource(ServerLevel level) { return getFluidType().canConvertToSource(defaultFluidState(), level, BlockPos.ZERO); }
    public boolean canConvertToSource(FluidState state, ServerLevel level, BlockPos pos) { return getFluidType().canConvertToSource(state, level, pos); }
    @Override protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        BlockEntity be = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, be);
    }
    @Override protected int getSlopeFindDistance(LevelReader r) { return slopeFindDistance; }
    @Override protected int getDropOff(LevelReader r) { return levelDecreasePerBlock; }
    @Override public Item getBucket() { return bucket != null ? bucket.get() : Items.AIR; }
    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter g, BlockPos pos, Fluid fluid, Direction dir) { return dir == Direction.DOWN && !isSame(fluid); }
    @Override public int getTickDelay(LevelReader r) { return tickRate; }
    @Override protected float getExplosionResistance() { return explosionResistance; }
    @Override protected BlockState createLegacyBlock(FluidState state) {
        return block != null ? block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state)) : Blocks.AIR.defaultBlockState();
    }
    @Override public boolean isSame(Fluid f) { return f == still.get() || f == flowing.get(); }
    @Override public Optional<SoundEvent> getPickupSound() { return Optional.ofNullable(getFluidType().getSound(SoundActions.BUCKET_FILL)); }

    public static class Flowing extends BaseFlowingFluid {
        public Flowing(Properties p) { super(p); registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7)); }
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> b) { super.createFluidStateDefinition(b); b.add(LEVEL); }
        @Override public int getAmount(FluidState s) { return s.getValue(LEVEL); }
        @Override public boolean isSource(FluidState s) { return false; }
    }

    public static class Source extends BaseFlowingFluid {
        public Source(Properties p) { super(p); }
        @Override public int getAmount(FluidState s) { return 8; }
        @Override public boolean isSource(FluidState s) { return true; }
    }

    public static class Properties {
        private final Supplier<? extends FluidType> fluidType;
        private final Supplier<? extends Fluid> still, flowing;
        private Supplier<? extends Item> bucket;
        private Supplier<? extends LiquidBlock> block;
        private int slopeFindDistance = 4, levelDecreasePerBlock = 1, tickRate = 5;
        private float explosionResistance = 1;
        public Properties(Supplier<? extends FluidType> fluidType, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) { this.fluidType = fluidType; this.still = still; this.flowing = flowing; }
        public Properties bucket(Supplier<? extends Item> v) { bucket = v; return this; }
        public Properties block(Supplier<? extends LiquidBlock> v) { block = v; return this; }
        public Properties slopeFindDistance(int v) { slopeFindDistance = v; return this; }
        public Properties levelDecreasePerBlock(int v) { levelDecreasePerBlock = v; return this; }
        public Properties explosionResistance(float v) { explosionResistance = v; return this; }
        public Properties tickRate(int v) { tickRate = v; return this; }
    }
}
