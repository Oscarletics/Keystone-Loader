package dev.keystone.compat.mixin;

import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1: Forge-style conditions are not handled here yet. */
@Mixin(SimpleJsonResourceReloadListener.class)
abstract class JsonConditionsMixin {}
