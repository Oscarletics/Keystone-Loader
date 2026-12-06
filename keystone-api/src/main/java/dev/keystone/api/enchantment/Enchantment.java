package dev.keystone.api.enchantment;

import dev.keystone.api.Identifier;

/** A registered enchantment (yours or vanilla's). */
public interface Enchantment {
    /** @return the id */ Identifier id();
    /** @return the highest level */ int maxLevel();
    /** @return the Keystone definition, or null for vanilla and other loaders' enchantments */ EnchantmentDefinition definition();
}
