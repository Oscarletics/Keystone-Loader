package net.neoforged.neoforge.transfer.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;

/**
 * NeoForge's fluid helpers (26.x transfer API), the world-placement parts: placing one bucket of a fluid like vanilla's
 * BucketItem.emptyContents (water evaporates where the environment says so, waterloggable blocks take it, replaceable
 * blocks are replaced) and the matching bucket sound and game event. Other members stay stubs (see StubRest).
 */
@dev.keystone.compat.StubRest
public final class FluidUtil {
    private FluidUtil() {}

    /**
     * @param resource the fluid to place (one source block)
     * @param player the player placing it, or null (e.g. a pump)
     * @param sound whether to play the bucket-empty sound and fire the fluid-place game event
     * @return whether the fluid was placed (or evaporated)
     */
    public static boolean tryPlaceFluid(FluidResource resource, Player player, Level level, BlockPos pos, boolean sound) {
        if (resource == null || resource.isEmpty() || level == null || pos == null) return false;
        Fluid fluid = resource.getFluid();
        if (!(fluid instanceof FlowingFluid flowing)) return false;
        BlockState state = level.getBlockState(pos);
        boolean replaceable = state.canBeReplaced(fluid);
        boolean container = state.getBlock() instanceof LiquidBlockContainer c && c.canPlaceLiquid(player, level, pos, state, fluid);
        if (!state.isAir() && !replaceable && !container) return false;
        if (level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos) && fluid.is(FluidTags.WATER)) {
            level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
            if (level instanceof ServerLevel sl) for (int i = 0; i < 8; i++)
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + Math.random(), pos.getY() + Math.random(), pos.getZ() + Math.random(), 1, 0, 0, 0, 0);
            return true;
        }
        if (container && !(replaceable && !(state.getBlock() instanceof LiquidBlockContainer))) {
            if (!((LiquidBlockContainer) state.getBlock()).placeLiquid(level, pos, state, flowing.getSource(false))) return false;
        } else {
            if (!level.isClientSide() && replaceable && !state.liquid()) level.destroyBlock(pos, true);
            if (!level.setBlock(pos, fluid.defaultFluidState().createLegacyBlock(), 11) && !state.getFluidState().isSource()) return false;
        }
        if (sound) triggerSoundAndGameEvent(resource, level, Vec3.atCenterOf(pos), player, false);
        return true;
    }

    /**
     * @param pickup true for filling a container (bucket fill sound, fluid pickup event), false for emptying one
     */
    public static void triggerSoundAndGameEvent(FluidResource resource, Level level, Vec3 pos, Player player, boolean pickup) {
        if (resource == null || resource.isEmpty() || level == null) return;
        SoundEvent s = null;
        try { s = resource.getFluidType().getSound(pickup ? SoundActions.BUCKET_FILL : SoundActions.BUCKET_EMPTY); } catch (RuntimeException ignored) {}
        if (s == null) {
            boolean lava = resource.getFluid().is(FluidTags.LAVA);
            s = pickup ? resource.getFluid().getPickupSound().orElse(lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
                    : lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
        }
        level.playSound(player, pos.x, pos.y, pos.z, s, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, pickup ? GameEvent.FLUID_PICKUP : GameEvent.FLUID_PLACE, pos);
    }
}
