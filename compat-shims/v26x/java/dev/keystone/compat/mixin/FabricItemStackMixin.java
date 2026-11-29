package dev.keystone.compat.mixin;

import net.fabricmc.fabric.api.item.v1.FabricItemStack;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** ItemStack gets Fabric API's FabricItemStack methods. */
@Mixin(ItemStack.class)
abstract class FabricItemStackMixin implements FabricItemStack {}
