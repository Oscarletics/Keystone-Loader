package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
/** Keystone checks the item tag as currently bound (tags of the reload in progress may not be bound yet). */
public record TagEmptyCondition(TagKey<Item> tag) implements ICondition {
    public static final MapCodec<TagEmptyCondition> CODEC = ResourceLocation.CODEC.fieldOf("tag").xmap(l -> new TagEmptyCondition(TagKey.create(Registries.ITEM, l)), c -> c.tag().location());
    public TagEmptyCondition(String ns, String path) { this(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, path))); }
    @Override public boolean test(IContext c) { return BuiltInRegistries.ITEM.getTag(tag).map(t -> t.size() == 0).orElse(true); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
