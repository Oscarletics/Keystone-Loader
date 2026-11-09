package net.neoforged.neoforge.common.world;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.biome.*;

/** Keeps its own copy of every value so the getters work (vanilla's builder fields are private). */
public class BiomeSpecialEffectsBuilder extends BiomeSpecialEffects.Builder {
    private int fog, water, waterFog, sky;
    private Optional<Integer> foliage = Optional.empty(), grass = Optional.empty();
    private BiomeSpecialEffects.GrassColorModifier grassModifier = BiomeSpecialEffects.GrassColorModifier.NONE;
    private Optional<AmbientParticleSettings> particle = Optional.empty();
    private Optional<Holder<SoundEvent>> loop = Optional.empty();
    private Optional<AmbientMoodSettings> mood = Optional.empty();
    private Optional<AmbientAdditionsSettings> additions = Optional.empty();
    private Optional<Music> music = Optional.empty();

    protected BiomeSpecialEffectsBuilder(int fogColor, int waterColor, int waterFogColor, int skyColor) { fogColor(fogColor); waterColor(waterColor); waterFogColor(waterFogColor); skyColor(skyColor); }
    public static BiomeSpecialEffectsBuilder create(int fogColor, int waterColor, int waterFogColor, int skyColor) { return new BiomeSpecialEffectsBuilder(fogColor, waterColor, waterFogColor, skyColor); }
    public static BiomeSpecialEffectsBuilder copyOf(BiomeSpecialEffects e) {
        BiomeSpecialEffectsBuilder b = create(e.getFogColor(), e.getWaterColor(), e.getWaterFogColor(), e.getSkyColor());
        b.grassColorModifier(e.getGrassColorModifier());
        e.getFoliageColorOverride().ifPresent(b::foliageColorOverride);
        e.getGrassColorOverride().ifPresent(b::grassColorOverride);
        e.getAmbientParticleSettings().ifPresent(b::ambientParticle);
        e.getAmbientLoopSoundEvent().ifPresent(b::ambientLoopSound);
        e.getAmbientMoodSettings().ifPresent(b::ambientMoodSound);
        e.getAmbientAdditionsSettings().ifPresent(b::ambientAdditionsSound);
        e.getBackgroundMusic().ifPresent(b::backgroundMusic);
        return b;
    }
    @Override public BiomeSpecialEffects.Builder fogColor(int v) { fog = v; return super.fogColor(v); }
    @Override public BiomeSpecialEffects.Builder waterColor(int v) { water = v; return super.waterColor(v); }
    @Override public BiomeSpecialEffects.Builder waterFogColor(int v) { waterFog = v; return super.waterFogColor(v); }
    @Override public BiomeSpecialEffects.Builder skyColor(int v) { sky = v; return super.skyColor(v); }
    @Override public BiomeSpecialEffects.Builder foliageColorOverride(int v) { foliage = Optional.of(v); return super.foliageColorOverride(v); }
    @Override public BiomeSpecialEffects.Builder grassColorOverride(int v) { grass = Optional.of(v); return super.grassColorOverride(v); }
    @Override public BiomeSpecialEffects.Builder grassColorModifier(BiomeSpecialEffects.GrassColorModifier v) { grassModifier = v; return super.grassColorModifier(v); }
    @Override public BiomeSpecialEffects.Builder ambientParticle(AmbientParticleSettings v) { particle = Optional.of(v); return super.ambientParticle(v); }
    @Override public BiomeSpecialEffects.Builder ambientLoopSound(Holder<SoundEvent> v) { loop = Optional.of(v); return super.ambientLoopSound(v); }
    @Override public BiomeSpecialEffects.Builder ambientMoodSound(AmbientMoodSettings v) { mood = Optional.of(v); return super.ambientMoodSound(v); }
    @Override public BiomeSpecialEffects.Builder ambientAdditionsSound(AmbientAdditionsSettings v) { additions = Optional.of(v); return super.ambientAdditionsSound(v); }
    @Override public BiomeSpecialEffects.Builder backgroundMusic(Music v) { music = Optional.ofNullable(v); return super.backgroundMusic(v); }
    public int getFogColor() { return fog; }
    public int waterColor() { return water; }
    public int getWaterFogColor() { return waterFog; }
    public int getSkyColor() { return sky; }
    public BiomeSpecialEffects.GrassColorModifier getGrassColorModifier() { return grassModifier; }
    public Optional<Integer> getFoliageColorOverride() { return foliage; }
    public Optional<Integer> getGrassColorOverride() { return grass; }
    public Optional<AmbientParticleSettings> getAmbientParticle() { return particle; }
    public Optional<Holder<SoundEvent>> getAmbientLoopSound() { return loop; }
    public Optional<AmbientMoodSettings> getAmbientMoodSound() { return mood; }
    public Optional<AmbientAdditionsSettings> getAmbientAdditionsSound() { return additions; }
    public Optional<Music> getBackgroundMusic() { return music; }
}
