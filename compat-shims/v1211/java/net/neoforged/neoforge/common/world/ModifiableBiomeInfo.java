package net.neoforged.neoforge.common.world;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

/** A biome's modifiable parts. Keystone applies modifiers through {@code dev.keystone.compat.neoforge.BiomeModifierLoader}. */
public class ModifiableBiomeInfo {
    private final BiomeInfo original; private BiomeInfo modified;
    public ModifiableBiomeInfo(BiomeInfo original) { this.original = original; }
    public BiomeInfo get() { return modified != null ? modified : original; }
    public BiomeInfo getOriginalBiomeInfo() { return original; }
    public BiomeInfo getModifiedBiomeInfo() { return modified; }
    public boolean applyBiomeModifiers(Holder<Biome> biome, List<BiomeModifier> modifiers, RegistryAccess access) {
        BiomeInfo.Builder b = BiomeInfo.Builder.copyOf(original);
        for (BiomeModifier.Phase p : BiomeModifier.Phase.values()) for (BiomeModifier m : modifiers) m.modify(biome, p, b);
        modified = b.build();
        return true;
    }

    public record BiomeInfo(Biome.ClimateSettings climateSettings, BiomeSpecialEffects effects, BiomeGenerationSettings generationSettings, MobSpawnSettings mobSpawnSettings) {
        public static class Builder {
            private final ClimateSettingsBuilder climate; private final BiomeSpecialEffectsBuilder effects;
            private final BiomeGenerationSettingsBuilder generation; private final MobSpawnSettingsBuilder spawns;
            private Builder(ClimateSettingsBuilder c, BiomeSpecialEffectsBuilder e, BiomeGenerationSettingsBuilder g, MobSpawnSettingsBuilder s) { climate = c; effects = e; generation = g; spawns = s; }
            public static Builder copyOf(BiomeInfo o) {
                return new Builder(ClimateSettingsBuilder.copyOf(o.climateSettings()), BiomeSpecialEffectsBuilder.copyOf(o.effects()),
                    new BiomeGenerationSettingsBuilder(o.generationSettings()), new MobSpawnSettingsBuilder(o.mobSpawnSettings()));
            }
            public BiomeInfo build() { return new BiomeInfo(climate.build(), effects.build(), generation.build(), spawns.build()); }
            public ClimateSettingsBuilder getClimateSettings() { return climate; }
            public BiomeSpecialEffectsBuilder getSpecialEffects() { return effects; }
            public BiomeGenerationSettingsBuilder getGenerationSettings() { return generation; }
            public MobSpawnSettingsBuilder getMobSpawnSettings() { return spawns; }
        }
    }
}
