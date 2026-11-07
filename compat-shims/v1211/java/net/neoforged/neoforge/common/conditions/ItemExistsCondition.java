package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
public record ItemExistsCondition(ResourceLocation item) implements ICondition {
    public static final MapCodec<ItemExistsCondition> CODEC = ResourceLocation.CODEC.fieldOf("item").xmap(ItemExistsCondition::new, ItemExistsCondition::item);
    public ItemExistsCondition(String ns, String path) { this(ResourceLocation.fromNamespaceAndPath(ns, path)); }
    @Override public boolean test(IContext c) { return BuiltInRegistries.ITEM.containsKey(item); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
