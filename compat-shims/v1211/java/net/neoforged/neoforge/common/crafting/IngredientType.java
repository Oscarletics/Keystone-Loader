package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Codecs of a custom ingredient type, registered in {@code neoforge:ingredient_serializer}. */
public record IngredientType<T extends ICustomIngredient>(MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
    public IngredientType(MapCodec<T> codec) { this(codec, ByteBufCodecs.fromCodecWithRegistries(codec.codec())); }
}
