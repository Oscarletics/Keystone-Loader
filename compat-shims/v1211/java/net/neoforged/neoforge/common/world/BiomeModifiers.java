package net.neoforged.neoforge.common.world;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** NeoForge's built-in biome modifier types (neoforge:add_features, remove_features, add_spawns, remove_spawns). */
public final class BiomeModifiers {
    private BiomeModifiers() {}

    private static <T> Codec<List<T>> oneOrMany(Codec<T> c) { return Codec.either(c.listOf(), c).xmap(e -> e.map(l -> l, List::of), l -> l.size() == 1 ? Either.right(l.get(0)) : Either.left(l)); }

    public record AddFeaturesBiomeModifier(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features, GenerationStep.Decoration step) implements BiomeModifier {
        public static final MapCodec<AddFeaturesBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(AddFeaturesBiomeModifier::biomes),
            PlacedFeature.LIST_CODEC.fieldOf("features").forGetter(AddFeaturesBiomeModifier::features),
            GenerationStep.Decoration.CODEC.fieldOf("step").forGetter(AddFeaturesBiomeModifier::step)).apply(i, AddFeaturesBiomeModifier::new));
        @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase == Phase.ADD && biomes.contains(biome)) for (Holder<PlacedFeature> f : features) builder.getGenerationSettings().addFeature(step, f);
        }
        @Override public MapCodec<? extends BiomeModifier> codec() { return CODEC; }
    }

    public record RemoveFeaturesBiomeModifier(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features, Set<GenerationStep.Decoration> steps) implements BiomeModifier {
        public static final MapCodec<RemoveFeaturesBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(RemoveFeaturesBiomeModifier::biomes),
            PlacedFeature.LIST_CODEC.fieldOf("features").forGetter(RemoveFeaturesBiomeModifier::features),
            oneOrMany(GenerationStep.Decoration.CODEC).<Set<GenerationStep.Decoration>>xmap(l -> EnumSet.copyOf(l), List::copyOf)
                .optionalFieldOf("steps", EnumSet.allOf(GenerationStep.Decoration.class)).forGetter(RemoveFeaturesBiomeModifier::steps)).apply(i, RemoveFeaturesBiomeModifier::new));
        public static RemoveFeaturesBiomeModifier allSteps(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features) { return new RemoveFeaturesBiomeModifier(biomes, features, EnumSet.allOf(GenerationStep.Decoration.class)); }
        @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase != Phase.REMOVE || !biomes.contains(biome)) return;
            for (GenerationStep.Decoration s : steps) builder.getGenerationSettings().getFeatures(s).removeIf(features::contains);
        }
        @Override public MapCodec<? extends BiomeModifier> codec() { return CODEC; }
    }

    public record AddSpawnsBiomeModifier(HolderSet<Biome> biomes, List<MobSpawnSettings.SpawnerData> spawners) implements BiomeModifier {
        public static final MapCodec<AddSpawnsBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(AddSpawnsBiomeModifier::biomes),
            oneOrMany(MobSpawnSettings.SpawnerData.CODEC).fieldOf("spawners").forGetter(AddSpawnsBiomeModifier::spawners)).apply(i, AddSpawnsBiomeModifier::new));
        public static AddSpawnsBiomeModifier singleSpawn(HolderSet<Biome> biomes, MobSpawnSettings.SpawnerData spawner) { return new AddSpawnsBiomeModifier(biomes, List.of(spawner)); }
        @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase == Phase.ADD && biomes.contains(biome)) for (MobSpawnSettings.SpawnerData d : spawners) builder.getMobSpawnSettings().addSpawn(d.type.getCategory(), d);
        }
        @Override public MapCodec<? extends BiomeModifier> codec() { return CODEC; }
    }

    public record RemoveSpawnsBiomeModifier(HolderSet<Biome> biomes, HolderSet<EntityType<?>> entityTypes) implements BiomeModifier {
        public static final MapCodec<RemoveSpawnsBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(RemoveSpawnsBiomeModifier::biomes),
            RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).fieldOf("entity_types").forGetter(RemoveSpawnsBiomeModifier::entityTypes)).apply(i, RemoveSpawnsBiomeModifier::new));
        @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase != Phase.REMOVE || !biomes.contains(biome)) return;
            for (MobCategory c : MobCategory.values()) builder.getMobSpawnSettings().getSpawner(c).removeIf(d -> entityTypes.contains(d.type.builtInRegistryHolder()));
        }
        @Override public MapCodec<? extends BiomeModifier> codec() { return CODEC; }
    }
}
