package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbility;

/** NeoForge's BlockState extension methods, mixed into BlockState by BlockStateExtMixin: each asks the block's IBlockExtension. */
@dev.keystone.compat.StubRest
public interface IBlockStateExtension {
    private BlockState self() { return (BlockState) (Object) this; }
    private IBlockExtension block() { return (IBlockExtension) self().getBlock(); }
    default float getFriction(LevelReader level, BlockPos pos, Entity entity) { return block().getFriction(self(), level, pos, entity); }
    default boolean hasDynamicLightEmission() { return block().hasDynamicLightEmission(self()); }
    default int getLightEmission(BlockGetter level, BlockPos pos) { return block().getLightEmission(self(), level, pos); }
    default boolean ignitedByLava(BlockGetter level, BlockPos pos, Direction face) { return block().ignitedByLava(self(), level, pos, face); }
    default boolean isLadder(LevelReader level, BlockPos pos, LivingEntity entity) { return block().isLadder(self(), level, pos, entity); }
    default boolean canHarvestBlock(BlockGetter level, BlockPos pos, Player player) { return block().canHarvestBlock(self(), level, pos, player); }
    default boolean onDestroyedByPlayer(Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) { return block().onDestroyedByPlayer(self(), level, pos, player, tool, willHarvest, fluid); }
    default void onDestroyedByPushReaction(Level level, BlockPos pos, Direction pushDirection, FluidState fluid) { block().onDestroyedByPushReaction(self(), level, pos, pushDirection, fluid); }
    default float getExplosionResistance(BlockGetter level, BlockPos pos, Explosion explosion) { return block().getExplosionResistance(self(), level, pos, explosion); }
    default ItemStack getCloneItemStack(BlockPos pos, LevelReader level, boolean includeData, Player player) { return block().getCloneItemStack(level, pos, self(), includeData, player); }
    default boolean addLandingEffects(ServerLevel level, BlockPos pos, BlockState state2, LivingEntity entity, int particles) { return block().addLandingEffects(self(), level, pos, state2, entity, particles); }
    default boolean addRunningEffects(Level level, BlockPos pos, Entity entity) { return block().addRunningEffects(self(), level, pos, entity); }
    default TriState canSustainPlant(BlockGetter level, BlockPos soilPos, Direction facing, BlockState plant) { return block().canSustainPlant(self(), level, soilPos, facing, plant); }
    default boolean isFertile(BlockGetter level, BlockPos pos) { return block().isFertile(self(), level, pos); }
    default int getExpDrop(LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool) { return block().getExpDrop(self(), level, pos, blockEntity, breaker, tool); }
    default BlockState rotate(LevelAccessor level, BlockPos pos, Rotation direction) { return block().rotate(self(), level, pos, direction); }
    default float getEnchantPowerBonus(LevelReader level, BlockPos pos) { return block().getEnchantPowerBonus(self(), level, pos); }
    default void onNeighborChange(LevelReader level, BlockPos pos, BlockPos neighbor) { block().onNeighborChange(self(), level, pos, neighbor); }
    default boolean shouldCheckWeakPower(SignalGetter level, BlockPos pos, Direction side) { return block().shouldCheckWeakPower(self(), level, pos, side); }
    default boolean getWeakChanges(LevelReader level, BlockPos pos) { return block().getWeakChanges(self(), level, pos); }
    /** Contextual sound. {@code Object} because 26.4 removed {@code SoundType}; see {@code IBlockExtension.getSoundType}. */
    default Object getSoundType(LevelReader level, BlockPos pos, Entity entity) {
        return dev.keystone.compat.neoforge.BlockSounds.stateSoundType(self(), level, pos, entity);
    }
    default Integer getBeaconColorMultiplier(LevelReader level, BlockPos pos, BlockPos beaconPos) { return block().getBeaconColorMultiplier(self(), level, pos, beaconPos); }
    default BlockState getStateAtViewpoint(BlockGetter level, BlockPos pos, Vec3 viewpoint) { return block().getStateAtViewpoint(self(), level, pos, viewpoint); }
    default boolean isSlimeBlock() { return block().isSlimeBlock(self()); }
    default boolean isStickyBlock() { return block().isStickyBlock(self()); }
    default boolean canStickTo(BlockState other) { return block().canStickTo(self(), other); }
    default boolean isFlammable(BlockGetter level, BlockPos pos, Direction face) { return block().isFlammable(self(), level, pos, face); }
    default int getFireSpreadSpeed(BlockGetter level, BlockPos pos, Direction face) { return block().getFireSpreadSpeed(self(), level, pos, face); }
    default int getFlammability(BlockGetter level, BlockPos pos, Direction face) { return block().getFlammability(self(), level, pos, face); }
    default boolean onCaughtFire(Level level, BlockPos pos, Direction face, LivingEntity igniter, ItemStack tool) { return block().onCaughtFire(self(), level, pos, face, igniter, tool); }
    default boolean isFireSource(LevelReader level, BlockPos pos, Direction side) { return block().isFireSource(self(), level, pos, side); }
    default boolean canEntityDestroy(BlockGetter level, BlockPos pos, Entity entity) { return block().canEntityDestroy(self(), level, pos, entity); }
    default boolean isBurning(BlockGetter level, BlockPos pos) { return block().isBurning(self(), level, pos); }
    default PathType getBlockPathType(BlockGetter level, BlockPos pos, Mob mob) { return block().getBlockPathType(self(), level, pos, mob); }
    default PathType getAdjacentBlockPathType(BlockGetter level, BlockPos pos, Mob mob, PathType originalType) { return block().getAdjacentBlockPathType(self(), level, pos, mob, originalType); }
    default boolean canDropFromExplosion(BlockGetter level, BlockPos pos, Explosion explosion) { return block().canDropFromExplosion(self(), level, pos, explosion); }
    default void onBlockExploded(ServerLevel level, BlockPos pos, Explosion explosion) { block().onBlockExploded(self(), level, pos, explosion); }
    default boolean collisionExtendsVertically(BlockGetter level, BlockPos pos, Entity collidingEntity) { return block().collisionExtendsVertically(self(), level, pos, collidingEntity); }
    default boolean shouldDisplayFluidOverlay(BlockAndLightGetter level, BlockPos pos, FluidState fluidState) { return block().shouldDisplayFluidOverlay(self(), level, pos, fluidState); }
    default BlockState getToolModifiedState(UseOnContext context, ItemAbility itemAbility, boolean simulate) { return block().getToolModifiedState(self(), context, itemAbility, simulate); }
    default boolean isScaffolding(LivingEntity entity) { return block().isScaffolding(self(), entity.level(), entity.blockPosition(), entity); }
    default void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState) { block().onBlockStateChange(level, pos, oldState, self()); }
    default boolean canBeHydrated(BlockGetter getter, BlockPos pos, FluidState fluid, BlockPos fluidPos) { return block().canBeHydrated(self(), getter, pos, fluid, fluidPos); }
    default BlockState getAppearance(BlockAndLightGetter level, BlockPos pos, Direction side, BlockState queryState, BlockPos queryPos) { return block().getAppearance(self(), level, pos, side, queryState, queryPos); }
    default boolean isEmpty() { return block().isEmpty(self()); }
    default boolean shouldHideAdjacentFluidFace(Direction selfFace, FluidState adjacentFluid) { return block().shouldHideAdjacentFluidFace(self(), selfFace, adjacentFluid); }
    default TriState canBeConnectedTo(Direction direction, Block other) { return block().canBeConnectedTo(self(), direction, other); }
}
