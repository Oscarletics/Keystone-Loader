package dev.keystone.compat.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
/** NeoForge-only extension; nothing to add on 1.20.1 (Forge uses NetworkHooks.openScreen). */
@Mixin(Player.class)
abstract class PlayerMenuExtMixin {}
