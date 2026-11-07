package dev.keystone.compat.mixin;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;
import org.spongepowered.asm.mixin.Mixin;

/** ItemStack gets NeoForge's IItemStackExtension methods (direct calls and method references from converted mods). */
@Mixin(ItemStack.class)
abstract class ItemStackExtMixin implements IItemStackExtension {}
