package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * NeoForge's Block extension methods (26.x shapes), mixed into {@link Block} by BlockExtMixin, so mod blocks override
 * them as on NeoForge and calls link. Defaults give vanilla's answer (null where NeoForge means "use vanilla"); Keystone
 * only routes a few of vanilla's own callers through them (see IBlockStateExtension). Members not written here are stubs.
 */
@dev.keystone.compat.StubRest
public interface IBlockExtension {
    private Block self() { return (Block) (Object) this; }
    default float getFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) { return self().getFriction(); }
    default boolean hasDynamicLightEmission(BlockState state) { return false; }
    default int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) { return state.getLightEmission(); }
    default boolean ignitedByLava(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return state.ignitedByLava(); }
    default boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) { return state.is(BlockTags.CLIMBABLE); }
    default boolean makesOpenTrapdoorAboveClimbable(BlockState state, LevelReader level, BlockPos pos, BlockState trapdoor) {
        return state.getBlock() instanceof LadderBlock && state.getValue(LadderBlock.FACING) == trapdoor.getValue(TrapDoorBlock.FACING);
    }
    default boolean isBurning(BlockState state, BlockGetter level, BlockPos pos) { return state.is(BlockTags.FIRE) || state.is(Blocks.LAVA); }
    default boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) { return !state.requiresCorrectToolForDrops() || player.hasCorrectToolForDrops(state); }
    /** Vanilla's break: the block's playerWillDestroy, then the block becomes the fluid that was there. */
    default boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) {
        self().playerWillDestroy(level, pos, state, player);
        return level.setBlock(pos, fluid.createLegacyBlock(), level.isClientSide() ? Block.UPDATE_ALL_IMMEDIATE : Block.UPDATE_ALL);
    }
    default void onDestroyedByPushReaction(BlockState state, Level level, BlockPos pos, Direction pushDirection, FluidState fluid) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }
    default float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) { return self().getExplosionResistance(); }
    /** BlockExtMixin answers this with vanilla's (protected) getCloneItemStack. */
    default ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) { return new ItemStack(self()); }
    default boolean addLandingEffects(BlockState state, ServerLevel level, BlockPos pos, BlockState state2, LivingEntity entity, int particles) { return false; }
    default boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) { return false; }
    default TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPos, Direction facing, BlockState plant) { return TriState.DEFAULT; }
    default boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) { return state.is(Blocks.FARMLAND) && state.getValue(FarmlandBlock.MOISTURE) > 0; }
    default int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool) { return 0; }
    default BlockState rotate(BlockState state, LevelAccessor level, BlockPos pos, Rotation direction) { return state.rotate(direction); }
    default float getEnchantPowerBonus(BlockState state, BlockGetter level, BlockPos pos) { return state.is(BlockTags.ENCHANTMENT_POWER_PROVIDER) ? 1f : 0f; }
    default void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {}
    default boolean shouldCheckWeakPower(BlockState state, SignalGetter level, BlockPos pos, Direction side) { return state.isRedstoneConductor(level, pos); }
    default boolean getWeakChanges(BlockState state, LevelReader level, BlockPos pos) { return false; }
    /** Contextual sound. {@code Object} because 26.4 removed {@code SoundType}; 26.1–26.3 overrides of that class are still called. */
    default Object getSoundType(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return dev.keystone.compat.neoforge.BlockSounds.blockSoundType(self(), state, level, pos, entity);
    }
    default Integer getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beaconPos) {
        return self() instanceof net.minecraft.world.level.block.BeaconBeamBlock b ? b.getColor().getTextureDiffuseColor() : null;
    }
    default BlockState getStateAtViewpoint(BlockState state, BlockGetter level, BlockPos pos, Vec3 viewpoint) { return state; }
    default PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) { return null; }
    default PathType getAdjacentBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob, PathType originalType) { return null; }
    default boolean isSlimeBlock(BlockState state) { return state.is(Blocks.SLIME_BLOCK); }
    default boolean isStickyBlock(BlockState state) { return state.is(Blocks.SLIME_BLOCK) || state.is(Blocks.HONEY_BLOCK); }
    default boolean canStickTo(BlockState state, BlockState other) {
        if (state.is(Blocks.HONEY_BLOCK) && other.is(Blocks.SLIME_BLOCK)) return false;
        if (state.is(Blocks.SLIME_BLOCK) && other.is(Blocks.HONEY_BLOCK)) return false;
        return isStickyBlock(state) || ((IBlockExtension) other.getBlock()).isStickyBlock(other);
    }
    default boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return getFlammability(state, level, pos, direction) > 0; }
    default int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return dev.keystone.compat.neoforge.Patched26.fireOdds(state, true); }
    default int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return dev.keystone.compat.neoforge.Patched26.fireOdds(state, false); }
    default boolean onCaughtFire(BlockState state, Level level, BlockPos pos, Direction direction, LivingEntity igniter, ItemStack tool) { return false; }
    default boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction direction) { return state.is(level.dimensionType().infiniburn()); }
    /** Ender dragons and withers respect vanilla's immune-block tags; everything else may destroy any block. */
    default boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        if (entity instanceof EnderDragon) return !state.is(BlockTags.DRAGON_IMMUNE);
        if (entity instanceof WitherBoss || entity instanceof WitherSkull) return WitherBoss.canDestroy(state);
        return true;
    }
    default boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) { return self().dropFromExplosion(explosion); }
    default void onBlockExploded(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        self().wasExploded(level, pos, explosion);
    }
    default boolean collisionExtendsVertically(BlockState state, BlockGetter level, BlockPos pos, Entity collidingEntity) {
        return state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES);
    }
    default boolean shouldDisplayFluidOverlay(BlockState state, BlockAndLightGetter level, BlockPos pos, FluidState fluidState) { return self() instanceof HalfTransparentBlock || self() instanceof LeavesBlock; }
    /** Vanilla's tool conversions: stripping logs (axe), flattening to paths (shovel), tilling (hoe); null = none. */
    default BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) { return dev.keystone.compat.neoforge.Patched26.toolModifiedState(state, context, itemAbility); }
    default boolean isScaffolding(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) { return state.is(Blocks.SCAFFOLDING); }
    default void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {}
    default boolean canBeHydrated(BlockState state, BlockGetter getter, BlockPos pos, FluidState fluid, BlockPos fluidPos) { return fluid.is(FluidTags.WATER); }
    default MapColor getMapColor(BlockState state, BlockGetter level, BlockPos pos, MapColor defaultColor) { return defaultColor; }
    default BlockState getAppearance(BlockState state, BlockAndLightGetter level, BlockPos pos, Direction side, BlockState queryState, BlockPos queryPos) { return state; }
    default PushReaction getPistonPushReaction(BlockState state) { return null; }
    default boolean isEmpty(BlockState state) { return state.isAir(); }
    default boolean shouldHideAdjacentFluidFace(BlockState state, Direction selfFace, FluidState adjacentFluid) { return state.getFluidState().getType().isSame(adjacentFluid.getType()); }
    default TriState canBeConnectedTo(BlockState state, Direction direction, Block other) { return TriState.DEFAULT; }
}
