package dev.keystone.compat.mixin.neo;

import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.neoforge.common.extensions.ItemInstanceExtension;
import org.spongepowered.asm.mixin.Mixin;

/** ItemStackTemplate gets NeoForge's ItemInstanceExtension methods, like ItemStack. */
@Mixin(ItemStackTemplate.class)
abstract class ItemStackTemplateExtMixin implements ItemInstanceExtension {}
