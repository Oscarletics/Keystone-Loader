package net.neoforged.neoforge.common.crafting;

import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/**
 * NeoForge custom ingredient (26.x shape). On a vanilla game Keystone keeps it inside a vanilla {@link Ingredient}
 * (see {@link dev.keystone.compat.neoforge.CustomIngredients}); the Ingredient then tests, lists and displays through it.
 */
public interface ICustomIngredient {
    boolean test(ItemStack stack);
    Stream<Holder<Item>> items();
    boolean isSimple();
    IngredientType<?> getType();

    default SlotDisplay display() {
        return new SlotDisplay.Composite(items().map(dev.keystone.compat.neoforge.CustomIngredients::displayForSingleItem).toList());
    }

    default Ingredient toVanilla() { return dev.keystone.compat.neoforge.CustomIngredients.wrap(this); }
}
