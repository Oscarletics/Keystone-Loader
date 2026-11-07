package dev.keystone.compat.mixin;

/** NeoForge-only hook; nothing to do on 1.20.1. */
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
abstract class ContainerScreenEventsMixin {}
