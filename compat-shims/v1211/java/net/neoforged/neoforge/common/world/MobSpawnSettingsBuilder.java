package net.neoforged.neoforge.common.world;

import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;

public class MobSpawnSettingsBuilder extends MobSpawnSettings.Builder {
    public MobSpawnSettingsBuilder(MobSpawnSettings orig) {
        creatureGenerationProbability(orig.getCreatureProbability());
        for (MobCategory c : MobCategory.values()) for (MobSpawnSettings.SpawnerData d : orig.getMobs(c).unwrap()) addSpawn(c, d);
        mobSpawnCosts.putAll(orig.mobSpawnCosts);
    }
    public Set<MobCategory> getSpawnerTypes() { return spawners.keySet(); }
    public List<MobSpawnSettings.SpawnerData> getSpawner(MobCategory type) { return spawners.computeIfAbsent(type, k -> new java.util.ArrayList<>()); }
    public Set<EntityType<?>> getEntityTypes() { return mobSpawnCosts.keySet(); }
    public MobSpawnSettings.MobSpawnCost getCost(EntityType<?> type) { return mobSpawnCosts.get(type); }
    public float getProbability() { return creatureGenerationProbability; }
    /** NeoForge's player-spawn flag is not part of vanilla 1.21.1 biomes; accepted and ignored. */
    public MobSpawnSettingsBuilder disablePlayerSpawn() { return this; }
    public MobSpawnSettingsBuilder removeSpawnCost(EntityType<?>... types) { for (EntityType<?> t : types) mobSpawnCosts.remove(t); return this; }
}
