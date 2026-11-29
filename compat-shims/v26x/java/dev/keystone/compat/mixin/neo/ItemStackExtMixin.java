package dev.keystone.compat.mixin.neo;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;
import org.spongepowered.asm.mixin.Mixin;

/** ItemStack gets NeoForge's IItemStackExtension (and ItemInstanceExtension) methods. */
@Mixin(ItemStack.class)
abstract class ItemStackExtMixin implements IItemStackExtension {}
