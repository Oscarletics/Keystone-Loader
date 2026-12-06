package dev.keystone.api.item;

/** A mutable stack of items. Custom data uses components on 1.20.5+ and NBT before. */
public interface ItemStack {
    /**
     * @return the item (air when empty)
     */ Item item();
    /**
     * @return count
     */ int count();
    /**
     * @param count new count
     */ void setCount(int count);
    /**
     * @return whether empty
     */ default boolean isEmpty() { return count() <= 0; }
    /**
     * @param enchantment enchantment id
     * @return its level on this stack (0 if absent)
     */ default int enchantmentLevel(dev.keystone.api.Identifier enchantment) { return dev.keystone.api.enchantment.Enchantments.level(this, enchantment); }
    /**
     * @param enchantment enchantment id
     * @param level the level
     * @return this stack
     */ default ItemStack enchant(dev.keystone.api.Identifier enchantment, int level) { dev.keystone.api.enchantment.Enchantments.apply(this, enchantment, level); return this; }
}
