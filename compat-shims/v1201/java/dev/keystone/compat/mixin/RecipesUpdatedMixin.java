package dev.keystone.compat.mixin;

/** NeoForge-only hook; nothing to do on 1.20.1. */
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.multiplayer.ClientPacketListener.class)
abstract class RecipesUpdatedMixin {}
