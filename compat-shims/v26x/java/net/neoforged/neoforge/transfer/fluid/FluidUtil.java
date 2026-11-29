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

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.transaction.RootCommitJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.slf4j.LoggerFactory;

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

    public static FluidStack getStack(ResourceHandler<FluidResource> handler, int index) {
        if (handler == null || index < 0 || index >= handler.size()) return FluidStack.EMPTY;
        return handler.getResource(index).toStack(handler.getAmountAsInt(index));
    }

    public static FluidStack getFirstStackContained(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return FluidStack.EMPTY;
        var access = ItemAccess.forStack(stack);
        if (access == null) return FluidStack.EMPTY;
        var handler = access.getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) return FluidStack.EMPTY;
        for (int i = 0; i < handler.size(); i++) {
            FluidStack found = getStack(handler, i);
            if (!found.isEmpty()) return found;
        }
        return FluidStack.EMPTY;
    }

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level, BlockPos pos, Direction side, TransactionContext transaction) {
        if (level == null || pos == null) return false;
        var fluidHandler = Capabilities.Fluid.BLOCK.getCapability(level, pos, null, null, side);
        return fluidHandler != null && interactWithFluidHandler(player, hand, pos, fluidHandler, transaction);
    }

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, BlockPos pos, ResourceHandler<FluidResource> handler, TransactionContext transaction) {
        if (player == null || handler == null) return false;
        var itemAccess = ItemAccess.forPlayerInteraction(player, hand).oneByOne();
        var handHandler = itemAccess.getCapability(Capabilities.Fluid.ITEM);
        if (handHandler == null) return false;
        return moveWithSound(handler, handHandler, player.level(), pos, player, transaction, true) != null
                || moveWithSound(handHandler, handler, player.level(), pos, player, transaction, false) != null;
    }

    private static ResourceStack<FluidResource> moveWithSound(ResourceHandler<FluidResource> from, ResourceHandler<FluidResource> to, Level level, BlockPos pos,
            Player player, TransactionContext transaction, boolean pickup) {
        if (player == null && pos == null) throw new IllegalArgumentException("Either player or pos must be provided.");
        var moved = ResourceHandlerUtil.moveFirst(from, to, fr -> true, Integer.MAX_VALUE, transaction);
        if (moved != null) playSoundAndGameEvent(moved.resource(), level, pos, player, transaction, pickup);
        return moved;
    }

    private static void playSoundAndGameEvent(FluidResource resource, Level level, BlockPos blockPos, Player player, TransactionContext transaction, boolean pickup) {
        if (player == null && blockPos == null) throw new IllegalArgumentException("Either player or blockPos must be provided.");
        Vec3 position = blockPos != null ? Vec3.atCenterOf(blockPos) : new Vec3(player.getX(), player.getY() + 0.5, player.getZ());
        if (transaction == null) triggerSoundAndGameEvent(resource, level, position, player, pickup);
        else {
            RootCommitJournal onRootCommit = new RootCommitJournal(() -> triggerSoundAndGameEvent(resource, level, position, player, pickup));
            onRootCommit.updateSnapshots(transaction);
        }
    }

    public static FluidStack tryPickupFluid(ResourceHandler<FluidResource> destination, Player player, Level level, BlockPos pos, Direction side, TransactionContext transaction) {
        FluidStack picked = tryPickupFluid(destination, player, level, pos, transaction);
        if (!picked.isEmpty() || destination == null) return picked;
        var handler = Capabilities.Fluid.BLOCK.getCapability(level, pos, null, null, side);
        if (handler == null) return FluidStack.EMPTY;
        try (var tx = Transaction.open(transaction)) {
            var moved = ResourceHandlerUtil.moveFirst(handler, destination, fr -> true, FluidType.BUCKET_VOLUME, tx);
            if (moved == null) return FluidStack.EMPTY;
            playSoundAndGameEvent(moved.resource(), level, pos, player, tx, true);
            tx.commit();
            return moved.resource().toStack(moved.amount());
        }
    }

    public static FluidStack tryPickupFluid(ResourceHandler<FluidResource> destination, Player player, Level level, BlockPos pos, TransactionContext transaction) {
        if (destination == null) return FluidStack.EMPTY;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BucketPickup bucketPickup) {
            return tryPickupFluid(destination, player, level, pos, bucketPickup, transaction);
        }
        return FluidStack.EMPTY;
    }

    private static FluidStack tryPickupFluid(ResourceHandler<FluidResource> destination, Player player, Level level, BlockPos pos, BucketPickup bucketPickup, TransactionContext transaction) {
        Fluid fluid = level.getFluidState(pos).getType();
        if (fluid == Fluids.EMPTY) return FluidStack.EMPTY;
        try (var tx = Transaction.open(transaction)) {
            var resource = FluidResource.of(fluid);
            int inserted = destination.insert(resource, FluidType.BUCKET_VOLUME, tx);
            if (inserted != FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
            if (level.getFluidState(pos).getType() != fluid) return FluidStack.EMPTY;
            ItemStack pickedUpStack = bucketPickup.pickupBlock(player, level, pos, level.getBlockState(pos));
            if (!(pickedUpStack.getItem() instanceof BucketItem)) {
                if (!pickedUpStack.isEmpty()) LoggerFactory.getLogger("Keystone").warn("Picked up stack is not a bucket. Fluid {} at {} picked up as {}.", BuiltInRegistries.FLUID.getKey(fluid), pos, pickedUpStack);
                return FluidStack.EMPTY;
            }
            FluidStack extracted = new FluidStack(fluid, FluidType.BUCKET_VOLUME);
            if (!resource.matches(extracted)) {
                LoggerFactory.getLogger("Keystone").warn("Fluid removed without being picked up. Fluid {} at {}.", BuiltInRegistries.FLUID.getKey(fluid), pos);
                return FluidStack.EMPTY;
            }
            playSoundAndGameEvent(resource, level, pos, player, tx, true);
            tx.commit();
            return extracted;
        }
    }

    public static FluidStack tryPlaceFluid(ResourceHandler<FluidResource> source, Player player, Level level, BlockPos pos, boolean validatePlaced, TransactionContext transaction) {
        if (source == null) return FluidStack.EMPTY;
        int size = source.size();
        for (int index = 0; index < size; ++index) {
            var resource = source.getResource(index);
            if (resource.isEmpty()) continue;
            try (var tx = Transaction.open(transaction)) {
                int amount = source.extract(index, resource, FluidType.BUCKET_VOLUME, tx);
                if (amount != FluidType.BUCKET_VOLUME) continue;
                if (tryPlaceFluid(resource, player, level, pos, true)) {
                    if (validatePlaced && level.getFluidState(pos).getType() == Fluids.EMPTY && !level.getBlockState(pos).getFluidState().is(resource.getFluid())) {
                        /* keep the existing Keystone placement result */
                    }
                    playSoundAndGameEvent(resource, level, pos, player, tx, false);
                    tx.commit();
                    return resource.toStack(FluidType.BUCKET_VOLUME);
                }
            }
        }
        return FluidStack.EMPTY;
    }
}
