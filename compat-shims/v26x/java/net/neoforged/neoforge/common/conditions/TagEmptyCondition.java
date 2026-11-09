package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
/** NeoForge 26.x "neoforge:tag_empty" for any registry. Keystone checks the tag in the load context, else as currently bound. */
public record TagEmptyCondition<T>(TagKey<T> tag) implements ICondition {
    public static final MapCodec<TagEmptyCondition<?>> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.optionalFieldOf("registry", Identifier.withDefaultNamespace("item")).forGetter(c -> c.tag().registry().identifier()),
            Identifier.CODEC.fieldOf("tag").forGetter(c -> c.tag().location())).apply(i, TagEmptyCondition::new));
    @SuppressWarnings({"unchecked", "rawtypes"})
    private TagEmptyCondition(Identifier registry, Identifier tag) { this((TagKey<T>) TagKey.create((ResourceKey) ResourceKey.createRegistryKey(registry), tag)); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override public boolean test(IContext c) {
        if (!c.getTag(tag).isEmpty()) return false;
        Registry r = BuiltInRegistries.REGISTRY.getValue(tag.registry().identifier());
        return r == null || ((java.util.Optional<?>) r.get((TagKey) tag)).map(s -> ((net.minecraft.core.HolderSet<?>) s).size() == 0).orElse(true);
    }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
