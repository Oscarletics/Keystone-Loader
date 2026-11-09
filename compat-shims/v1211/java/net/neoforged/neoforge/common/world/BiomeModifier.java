package net.neoforged.neoforge.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** A data-driven change to biomes (data/&lt;ns&gt;/neoforge/biome_modifier/*.json), applied by Keystone when a server starts. */
public interface BiomeModifier {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Codec<BiomeModifier> DIRECT_CODEC = ((Codec<MapCodec<? extends BiomeModifier>>) (Codec) NeoForgeRegistries.BIOME_MODIFIER_SERIALIZERS.byNameCodec())
        .dispatch(BiomeModifier::codec, Function.identity());

    void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder);
    MapCodec<? extends BiomeModifier> codec();

    enum Phase { BEFORE_EVERYTHING, ADD, REMOVE, MODIFY, AFTER_EVERYTHING }
}
