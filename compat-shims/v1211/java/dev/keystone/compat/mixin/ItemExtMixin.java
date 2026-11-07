package dev.keystone.compat.mixin;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.extensions.IItemExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Item gets the supported NeoForge IItemExtension methods (so mod overrides and super calls link). */
@Mixin(Item.class)
abstract class ItemExtMixin implements IItemExtension {}
