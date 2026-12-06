package dev.keystone.api.enchantment;

/** Which items an enchantment applies to (and the equipment slots it works in). */
public enum EnchantmentTarget {
    /** swords and axes; main hand */ WEAPON,
    /** pickaxes, axes, shovels, hoes; main hand */ MINING,
    /** any armor piece */ ARMOR,
    /** helmets */ HEAD,
    /** chestplates */ CHEST,
    /** leggings */ LEGS,
    /** boots */ FEET,
    /** bows; main hand */ BOW,
    /** crossbows; main hand */ CROSSBOW,
    /** tridents; main hand */ TRIDENT,
    /** fishing rods; main hand */ FISHING_ROD,
    /** anything with durability; any slot */ DURABILITY
}
