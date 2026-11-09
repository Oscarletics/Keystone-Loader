package net.neoforged.neoforge.common.world;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class BiomeGenerationSettingsBuilder extends BiomeGenerationSettings.PlainBuilder {
    public BiomeGenerationSettingsBuilder(BiomeGenerationSettings orig) {
        for (GenerationStep.Carving c : GenerationStep.Carving.values()) orig.getCarvers(c).forEach(h -> addCarver(c, h));
        List<HolderSet<PlacedFeature>> f = orig.features();
        for (int i = 0; i < f.size(); i++) { addFeatureStepsUpTo(i); for (Holder<PlacedFeature> h : f.get(i)) addFeature(i, h); }
    }
    public List<Holder<PlacedFeature>> getFeatures(GenerationStep.Decoration stage) { addFeatureStepsUpTo(stage.ordinal()); return features.get(stage.ordinal()); }
    public List<Holder<ConfiguredWorldCarver<?>>> getCarvers(GenerationStep.Carving stage) { return carvers.computeIfAbsent(stage, k -> new java.util.ArrayList<>()); }
}
