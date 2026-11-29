package dev.keystone.compat.mixin.neo;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.BlockStateModelExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Official tessellation calls the contextual collectParts (level/pos/state) instead of the vanilla 2-arg overload. */
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    @Redirect(
            method = "tesselateBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;collectParts(Lnet/minecraft/util/RandomSource;Ljava/util/List;)V"))
    private void keystone$collectParts(
            BlockStateModel model,
            RandomSource random,
            List<BlockStateModelPart> parts,
            BlockQuadOutput output,
            float x,
            float y,
            float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            BlockStateModel modelAgain,
            long seed) {
        if (model instanceof BlockStateModelExtension ext) {
            ext.collectParts(level, pos, state, random, parts);
        } else {
            model.collectParts(random, parts);
        }
    }
}
