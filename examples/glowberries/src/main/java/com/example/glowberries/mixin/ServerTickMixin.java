package com.example.glowberries.mixin;

import com.example.glowberries.GlowStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Direct-access example: a Mixin into the game's server tick (26.x names are unobfuscated, so no refmap).
 * Only applied on the versions listed in this mod's {@code direct} block.
 */
@Mixin(targets = "net.minecraft.server.MinecraftServer")
public abstract class ServerTickMixin {
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void glowberries$countTick(CallbackInfo ci) {
        GlowStats.SERVER_TICKS.incrementAndGet();
    }
}
