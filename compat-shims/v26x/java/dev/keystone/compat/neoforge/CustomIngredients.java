package dev.keystone.compat.neoforge;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;

/**
 * NeoForge custom ingredients on a vanilla 26.x game. NeoForge patches {@code Ingredient} with a second state (a
 * custom ingredient instead of a HolderSet). Keystone gives Ingredient a field for it (IngredientExtMixin): the
 * instance keeps an empty HolderSet, and test / items / display / equality ask the custom ingredient instead.
 * The vanilla constructor refuses an empty set, so the instance is allocated without it.
 */
public final class CustomIngredients {
    private CustomIngredients() {}

    /** Ingredient members Keystone adds (IngredientExtMixin). */
    public interface Holder26 {
        ICustomIngredient keystone$custom();
        void keystone$setCustom(ICustomIngredient custom);
        void keystone$setValues(HolderSet<Item> values);
    }

    /** NeoForge's {@code new Ingredient(ICustomIngredient)} / {@code ICustomIngredient.toVanilla()}. */
    public static Ingredient wrap(ICustomIngredient custom) {
        Objects.requireNonNull(custom, "custom ingredient");
        Ingredient i;
        try {
            i = (Ingredient) UnsafeHolder.U.allocateInstance(Ingredient.class);
        } catch (InstantiationException e) {
            throw new IllegalStateException("Keystone could not create a custom Ingredient", e);
        }
        Holder26 h = (Holder26) (Object) i;
        h.keystone$setValues(HolderSet.empty());
        h.keystone$setCustom(custom);
        return i;
    }

    /** @return the custom ingredient inside, or null for a plain one */
    public static ICustomIngredient custom(Ingredient i) {
        return i == null ? null : ((Holder26) (Object) i).keystone$custom();
    }

    /** Vanilla's private Ingredient.displayForSingleItem: the item, plus its crafting remainder if it has one. */
    public static SlotDisplay displayForSingleItem(Holder<Item> item) {
        SlotDisplay input = new SlotDisplay.ItemSlotDisplay(item);
        ItemStackTemplate remainder = item.value().getCraftingRemainder();
        return remainder != null ? new SlotDisplay.WithRemainder(input, new SlotDisplay.ItemStackSlotDisplay(remainder)) : input;
    }

    /** A holder for the custom ingredient's items, for code that reads Ingredient.values directly. */
    public static List<Holder<Item>> items(ICustomIngredient c) {
        return c.items().toList();
    }

    public static boolean test(ICustomIngredient c, ItemStack stack) { return stack != null && c.test(stack); }

    private static final class UnsafeHolder {
        static final sun.misc.Unsafe U;
        static {
            try {
                java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                U = (sun.misc.Unsafe) f.get(null);
            } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
        }
    }
}
