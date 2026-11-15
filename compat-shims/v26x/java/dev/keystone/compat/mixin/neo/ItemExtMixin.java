package dev.keystone.compat.mixin.neo;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.extensions.IItemExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Item gets NeoForge's IItemExtension methods (so mod overrides, super calls and direct calls link). */
@Mixin(Item.class)
abstract class ItemExtMixin implements IItemExtension {}
