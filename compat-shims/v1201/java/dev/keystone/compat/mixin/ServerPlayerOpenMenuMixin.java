package dev.keystone.compat.mixin;

/** NeoForge-only (1.20.1 Forge uses NetworkHooks.openScreen). */
@org.spongepowered.asm.mixin.Mixin(net.minecraft.server.level.ServerPlayer.class)
abstract class ServerPlayerOpenMenuMixin {}
