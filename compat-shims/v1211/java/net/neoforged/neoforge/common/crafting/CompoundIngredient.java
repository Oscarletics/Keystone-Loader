package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import dev.keystone.compat.neoforge.CustomIngredients;

/** Matches any child ingredient. */
public record CompoundIngredient(List<Ingredient> children) implements ICustomIngredient {
    public static final MapCodec<CompoundIngredient> CODEC = CustomIngredients.listField("children", "ingredients").xmap(CompoundIngredient::new, CompoundIngredient::children);
    public static final IngredientType<CompoundIngredient> TYPE = new IngredientType<>(CODEC);
    public static Ingredient of(Ingredient... children) { return children.length == 1 ? children[0] : new CompoundIngredient(List.of(children)).toVanilla(); }
    @Override public Stream<ItemStack> getItems() { return children.stream().flatMap(i -> Stream.of(i.getItems())); }
    @Override public boolean test(ItemStack s) { for (Ingredient i : children) if (i.test(s)) return true; return false; }
    @Override public boolean isSimple() { for (Ingredient i : children) if (!CustomIngredients.isSimple(i)) return false; return true; }
    @Override public IngredientType<?> getType() { return TYPE; }
}
