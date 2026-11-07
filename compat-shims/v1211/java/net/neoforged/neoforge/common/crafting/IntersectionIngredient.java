package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import dev.keystone.compat.neoforge.CustomIngredients;

/** Matches every child ingredient. */
public record IntersectionIngredient(List<Ingredient> children) implements ICustomIngredient {
    public static final MapCodec<IntersectionIngredient> CODEC = CustomIngredients.listField("children", "children").xmap(IntersectionIngredient::new, IntersectionIngredient::children);
    public static final IngredientType<IntersectionIngredient> TYPE = new IngredientType<>(CODEC);
    public static Ingredient of(Ingredient... children) { return new IntersectionIngredient(List.of(children)).toVanilla(); }
    @Override public Stream<ItemStack> getItems() { return children.isEmpty() ? Stream.empty() : Stream.of(children.get(0).getItems()).filter(this::test); }
    @Override public boolean test(ItemStack s) { for (Ingredient i : children) if (!i.test(s)) return false; return true; }
    @Override public boolean isSimple() { return false; }
    @Override public IngredientType<?> getType() { return TYPE; }
}
