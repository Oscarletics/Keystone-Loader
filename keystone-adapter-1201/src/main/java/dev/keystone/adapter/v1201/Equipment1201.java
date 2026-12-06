package dev.keystone.adapter.v1201;

import dev.keystone.api.item.ArmorMaterial;
import dev.keystone.api.item.ArmorSlot;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.item.ToolTier;
import dev.keystone.api.item.ToolType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;

/** Builds tool and armour items on 1.20.1. Some tool constructors are protected on the official jar. */
final class Equipment1201 {
    private Equipment1201() {}

    static Item create(Item.Properties p, ItemDefinition d) {
        if (d.durability() > 0) p.durability(d.durability());
        if (d.toolType() != null) return tool(p, d);
        if (d.armorSlot() != null) return new ArmorItem(armorMaterial(d.armorMaterial()), armorType(d.armorSlot()), p);
        return new Item(p);
    }

    private static Item tool(Item.Properties p, ItemDefinition d) {
        Tier t = tier(d.toolTier());
        return switch (d.toolType()) {
            case SWORD -> new SwordItem(t, 3, -2.4f, p);
            case SHOVEL -> new ShovelItem(t, 1.5f, -3.0f, p);
            case PICKAXE -> construct(PickaxeItem.class, t, 1, -2.8f, p);
            case AXE -> construct(AxeItem.class, t, 6.0f, -3.1f, p);
            case HOE -> construct(HoeItem.class, t, -2, -1.0f, p);
        };
    }

    private static Item construct(Class<? extends Item> type, Tier tier, Object damage, float speed, Item.Properties p) {
        try {
            for (var ctor : type.getDeclaredConstructors()) {
                Class<?>[] a = ctor.getParameterTypes();
                if (a.length == 4 && a[0] == Tier.class && a[3] == Item.Properties.class) {
                    ctor.setAccessible(true);
                    Object dmg = a[1] == int.class || a[1] == Integer.class ? ((Number) damage).intValue() : ((Number) damage).floatValue();
                    return (Item) ctor.newInstance(tier, dmg, speed, p);
                }
            }
            throw new IllegalStateException("No tool constructor on " + type.getName());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Could not construct " + type.getSimpleName(), e);
        }
    }

    static Tier tier(ToolTier tier) {
        switch (tier.name()) {
            case "wood": return Tiers.WOOD;
            case "stone": return Tiers.STONE;
            case "gold": return Tiers.GOLD;
            case "diamond": return Tiers.DIAMOND;
            case "netherite": return Tiers.NETHERITE;
            default: return Tiers.IRON;
        }
    }

    static ArmorMaterials armorMaterial(ArmorMaterial m) {
        switch (m.name()) {
            case "leather": return ArmorMaterials.LEATHER;
            case "chain": return ArmorMaterials.CHAIN;
            case "gold": return ArmorMaterials.GOLD;
            case "diamond": return ArmorMaterials.DIAMOND;
            case "netherite": return ArmorMaterials.NETHERITE;
            case "turtle": return ArmorMaterials.TURTLE;
            default: return ArmorMaterials.IRON;
        }
    }

    static ArmorItem.Type armorType(ArmorSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorItem.Type.HELMET;
            case CHEST -> ArmorItem.Type.CHESTPLATE;
            case LEGS -> ArmorItem.Type.LEGGINGS;
            case FEET -> ArmorItem.Type.BOOTS;
        };
    }
}
