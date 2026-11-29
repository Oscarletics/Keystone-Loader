package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.HopperBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hoppers move items into and out of blocks that only expose NeoForge's item capability (no vanilla Container),
 * as NeoForge's own hopper patch does. Vanilla containers keep the vanilla path.
 */
@Mixin(HopperBlockEntity.class)
abstract class HopperCapabilityMixin {
    @Inject(method = "ejectItems", at = @At("HEAD"), cancellable = true)
    private static void keystone$ejectToCapability(Level level, BlockPos pos, HopperBlockEntity hopper, CallbackInfoReturnable<Boolean> cir) {
        net.minecraft.core.Direction facing = hopper.getBlockState().getValue(HopperBlock.FACING);
        BlockPos target = pos.relative(facing);
        if (HopperBlockEntity.getContainerAt(level, target) != null) return;
        Boolean r = HopperBridge.insert(level, target, facing.getOpposite(), hopper);
        if (r != null) cir.setReturnValue(r);
    }

    @Inject(method = "suckInItems", at = @At("HEAD"), cancellable = true)
    private static void keystone$suckFromCapability(Level level, Hopper hopper, CallbackInfoReturnable<Boolean> cir) {
        BlockPos above = BlockPos.containing(hopper.getLevelX(), hopper.getLevelY() + 1.0, hopper.getLevelZ());
        if (HopperBlockEntity.getContainerAt(level, above) != null) return;
        Boolean r = HopperBridge.extract(level, above, net.minecraft.core.Direction.DOWN, hopper);
        if (r != null) cir.setReturnValue(r);
    }
}
