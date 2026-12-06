package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Entities26;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Publishes the biome being spawned into so natural-spawn rules can filter. */
@Mixin(NaturalSpawner.class)
public class NaturalSpawnerMixin {
    @Inject(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V", at = @At("HEAD"))
    private static void keystone$biomeHead(MobCategory category, ServerLevel level, ChunkAccess chunk, BlockPos pos,
                                           NaturalSpawner.SpawnPredicate predicate, NaturalSpawner.AfterSpawnCallback after, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.set(Entities26.biomeId(level, pos));
    }

    @Inject(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V", at = @At("RETURN"))
    private static void keystone$biomeReturn(MobCategory category, ServerLevel level, ChunkAccess chunk, BlockPos pos,
                                             NaturalSpawner.SpawnPredicate predicate, NaturalSpawner.AfterSpawnCallback after, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.remove();
    }

    @Inject(method = "spawnMobsForChunkGeneration(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/util/RandomSource;)V", at = @At("HEAD"), require = 0)
    private static void keystone$chunkHeadPos(ServerLevelAccessor level, BlockPos pos, ChunkPos chunk, RandomSource random, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.set(Entities26.biomeId(level, pos));
    }

    @Inject(method = "spawnMobsForChunkGeneration(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/util/RandomSource;)V", at = @At("RETURN"), require = 0)
    private static void keystone$chunkReturnPos(ServerLevelAccessor level, BlockPos pos, ChunkPos chunk, RandomSource random, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.remove();
    }

    @Inject(method = "spawnMobsForChunkGeneration(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/Holder;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/util/RandomSource;)V", at = @At("HEAD"), require = 0)
    private static void keystone$chunkHeadHolder(ServerLevelAccessor level, Holder<Biome> biome, ChunkPos chunk, RandomSource random, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.set(Entities26.biomeId(biome));
    }

    @Inject(method = "spawnMobsForChunkGeneration(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/Holder;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/util/RandomSource;)V", at = @At("RETURN"), require = 0)
    private static void keystone$chunkReturnHolder(ServerLevelAccessor level, Holder<Biome> biome, ChunkPos chunk, RandomSource random, CallbackInfo ci) {
        Entities26.CURRENT_BIOME.remove();
    }
}
