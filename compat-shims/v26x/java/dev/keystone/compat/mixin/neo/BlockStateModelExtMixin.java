package dev.keystone.compat.mixin.neo;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.neoforged.neoforge.client.extensions.BlockStateModelExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Vanilla blockstate models get NeoForge's contextual collectParts / particle / flags. */
@Mixin(BlockStateModel.class)
public interface BlockStateModelExtMixin extends BlockStateModelExtension {}
