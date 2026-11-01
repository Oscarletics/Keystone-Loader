package dev.keystone.compat.mixin;

import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
/** 1.20.1 binds holder values at registration already. */
@Mixin(MappedRegistry.class)
abstract class RegistryBindMixin {}
