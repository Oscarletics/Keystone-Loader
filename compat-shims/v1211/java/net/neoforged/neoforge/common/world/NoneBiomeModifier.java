package net.neoforged.neoforge.common.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

public final class NoneBiomeModifier implements BiomeModifier {
    public static final NoneBiomeModifier INSTANCE = new NoneBiomeModifier();
    public static final MapCodec<NoneBiomeModifier> CODEC = MapCodec.unit(INSTANCE);
    private NoneBiomeModifier() {}
    @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {}
    @Override public MapCodec<? extends BiomeModifier> codec() { return CODEC; }
}
