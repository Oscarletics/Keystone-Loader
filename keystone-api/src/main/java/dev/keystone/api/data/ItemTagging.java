package dev.keystone.api.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.item.ItemDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * Puts Keystone tools, armour and other durable items into the vanilla item tags that decide what can be enchanted
 * (the enchanting table, the anvil, {@code /enchant}, and loot enchanting) on Minecraft 1.21 and later, where those
 * rules are data. Mods never call this: adapters do it for every registered {@link ItemDefinition}, so a Keystone
 * sword behaves like an iron sword, a Keystone helmet like an iron helmet, and so on.
 */
public final class ItemTagging {
    private ItemTagging() {}

    /**
     * The vanilla item tags an item belongs in, from its definition.
     * @param d the item
     * @return tag ids such as {@code minecraft:swords} and {@code minecraft:enchantable/sharp_weapon}
     */
    public static List<String> tagsFor(ItemDefinition d) {
        List<String> t = new ArrayList<String>();
        if (d.toolType() != null) {
            switch (d.toolType()) {
                case SWORD:
                    add(t, "swords", "enchantable/sword", "enchantable/weapon", "enchantable/sharp_weapon", "enchantable/melee_weapon",
                            "enchantable/fire_aspect", "enchantable/sweeping");
                    break;
                case AXE:
                    add(t, "axes", "enchantable/mining", "enchantable/mining_loot", "enchantable/weapon", "enchantable/sharp_weapon", "enchantable/melee_weapon");
                    break;
                case PICKAXE: add(t, "pickaxes", "enchantable/mining", "enchantable/mining_loot"); break;
                case SHOVEL: add(t, "shovels", "enchantable/mining", "enchantable/mining_loot"); break;
                default: add(t, "hoes", "enchantable/mining", "enchantable/mining_loot"); break;
            }
        } else if (d.armorSlot() != null) {
            switch (d.armorSlot()) {
                case HEAD: add(t, "enchantable/head_armor"); break;
                case CHEST: add(t, "enchantable/chest_armor"); break;
                case LEGS: add(t, "enchantable/leg_armor"); break;
                default: add(t, "enchantable/foot_armor"); break;
            }
            add(t, "enchantable/armor", "enchantable/equippable");
        } else if (d.durability() <= 0) {
            return t;
        }
        add(t, "enchantable/durability", "enchantable/vanishing");
        return t;
    }

    private static void add(List<String> out, String... tags) {
        for (String s : tags) out.add("minecraft:" + s);
    }

    /**
     * Adds an item to its enchantment-related vanilla tags (call when the item is registered).
     * @param id the item id
     * @param d its definition
     */
    public static void register(Identifier id, ItemDefinition d) {
        for (String tag : tagsFor(d)) Tags.add(TagType.ITEM, Identifier.parse(tag), id.toString());
    }
}
