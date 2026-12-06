package dev.keystone.api.enchantment;

import dev.keystone.api.Identifier;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.spi.KeystoneRuntime;

import java.util.Map;

/**
 * Reading and applying enchantments on item stacks. Register new ones with {@link Registries#enchantments()}.
 * On 1.21+ enchantments live in the world's registries, so these work once a world (or server) is running.
 */
public final class Enchantments {
    private Enchantments() {}

    /**
     * @param stack the stack
     * @param enchantment enchantment id
     * @return its level on the stack (0 if absent)
     */
    public static int level(ItemStack stack, Identifier enchantment) { return KeystoneRuntime.get().enchantmentLevel(stack, enchantment); }

    /**
     * Adds (or raises) an enchantment on a stack, ignoring compatibility rules.
     * @param stack the stack
     * @param enchantment enchantment id
     * @param level the level
     * @return whether the enchantment exists
     */
    public static boolean apply(ItemStack stack, Identifier enchantment, int level) { return KeystoneRuntime.get().enchant(stack, enchantment, level); }

    /**
     * @param stack the stack
     * @return every enchantment on it with its level
     */
    public static Map<Identifier, Integer> all(ItemStack stack) { return KeystoneRuntime.get().enchantments(stack); }

    /**
     * Makes an enchanted book.
     * @param enchantment enchantment id
     * @param level the level
     * @return the book
     */
    public static ItemStack book(Identifier enchantment, int level) { return KeystoneRuntime.get().enchantedBook(enchantment, level); }
}
