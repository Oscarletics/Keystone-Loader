package dev.keystone.compat.mixin;

import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;

/** Item gets Fabric API's FabricItem defaults (mods call them, e.g. JEI's anvil recipes). */
@Mixin(Item.class)
abstract class FabricItemMixin implements FabricItem {}
