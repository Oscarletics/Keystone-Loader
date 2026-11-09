package net.neoforged.neoforge.common.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** A load condition ("neoforge:conditions" in data files). Types live in {@code neoforge:condition_codecs}. */
public interface ICondition {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Codec<ICondition> CODEC = ((Codec<MapCodec<? extends ICondition>>) (Codec) NeoForgeRegistries.CONDITION_SERIALIZERS.byNameCodec()).dispatch(ICondition::codec, Function.identity());
    Codec<List<ICondition>> LIST_CODEC = CODEC.listOf();

    boolean test(IContext context);
    MapCodec<? extends ICondition> codec();

    interface IContext {
        IContext EMPTY = new IContext() { public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) { return Collections.emptyMap(); } };
        IContext TAGS_INVALID = new IContext() { public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry) { throw new UnsupportedOperationException("Usage of tag-based conditions is not permitted in this context!"); } };
        default <T> Collection<Holder<T>> getTag(TagKey<T> tag) { return getAllTags(tag.registry()).getOrDefault(tag.location(), Set.of()); }
        //26x default <T> boolean isTagLoaded(TagKey<T> tag) { return !getTag(tag).isEmpty(); }
        <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> registry);
    }
}
