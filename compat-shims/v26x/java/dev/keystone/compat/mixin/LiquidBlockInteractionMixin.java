package dev.keystone.compat.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** NeoForge's FluidInteractionRegistry: modded interactions run before vanilla's lava/water rules. */
@Mixin(LiquidBlock.class)
abstract class LiquidBlockInteractionMixin {
    @Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true)
    private void keystone$modInteractions(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (net.neoforged.neoforge.fluids.FluidInteractionRegistry.canInteract(level, pos)) cir.setReturnValue(false);
    }
}
