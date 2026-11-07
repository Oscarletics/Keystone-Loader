package dev.keystone.compat.mixin;

/** NeoForge-only hook; nothing to do on 1.20.1. */
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer.class)
abstract class CustomItemRendererMixin {}
