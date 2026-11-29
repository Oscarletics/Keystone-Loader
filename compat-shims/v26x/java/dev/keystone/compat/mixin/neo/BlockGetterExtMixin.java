package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.common.extensions.IBlockGetterExtension;
import org.spongepowered.asm.mixin.Mixin;

/** BlockGetter gets NeoForge's getModelData so dynamic blockstate models can read block-entity data. */
@Mixin(BlockGetter.class)
public interface BlockGetterExtMixin extends IBlockGetterExtension {}
