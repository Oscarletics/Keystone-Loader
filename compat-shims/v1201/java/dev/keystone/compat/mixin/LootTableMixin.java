package dev.keystone.compat.mixin;

import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1: global loot modifiers are not applied here yet. */
@Mixin(LootTable.class)
abstract class LootTableMixin {}
