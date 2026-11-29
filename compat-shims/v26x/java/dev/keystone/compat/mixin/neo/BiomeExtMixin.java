package dev.keystone.compat.mixin.neo;

import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge's Biome.getModifiedClimateSettings(); Keystone applies no biome modifiers on 26.x, so it is the biome's own. */
@Mixin(Biome.class)
abstract class BiomeExtMixin {
    @Shadow @Final private Biome.ClimateSettings climateSettings;
    public Biome.ClimateSettings getModifiedClimateSettings() { return climateSettings; }
}
