package net.neoforged.neoforge.common.crafting;

import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** NeoForge custom ingredient. Keystone stores it inside a vanilla {@link Ingredient} (see CustomIngredients). */
public interface ICustomIngredient {
    boolean test(ItemStack stack);
    Stream<ItemStack> getItems();
    boolean isSimple();
    IngredientType<?> getType();
    default Ingredient toVanilla() { return dev.keystone.compat.neoforge.CustomIngredients.wrap(this); }
}
