package dev.keystone.adapter.v1211;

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

/** Builds tool and armour items on 1.21.1. */
final class Equipment1211 {
    private Equipment1211() {}

    static Item create(Item.Properties p, ItemDefinition d) {
        if (d.durability() > 0) p.durability(d.durability());
        if (d.toolType() != null) return tool(p, d);
        if (d.armorSlot() != null) {
            // 1.21.1 armour has no built-in durability: without it the item is not damageable, so never enchantable at a table.
            if (d.durability() <= 0) p.durability(armorType(d.armorSlot()).getDurability(durabilityFactor(d.armorMaterial())));
            return new ArmorItem(armorMaterial(d.armorMaterial()), armorType(d.armorSlot()), p);
        }
        return new Item(p);
    }

    private static Item tool(Item.Properties p, ItemDefinition d) {
        Tier t = tier(d.toolTier());
        // Attack attributes come from the vanilla item class + properties.
        return switch (d.toolType()) {
            case SWORD -> new SwordItem(t, p.attributes(SwordItem.createAttributes(t, 3, -2.4f)));
            case PICKAXE -> new PickaxeItem(t, p.attributes(net.minecraft.world.item.DiggerItem.createAttributes(t, 1.0f, -2.8f)));
            case AXE -> new AxeItem(t, p.attributes(net.minecraft.world.item.DiggerItem.createAttributes(t, 6.0f, -3.1f)));
            case SHOVEL -> new ShovelItem(t, p.attributes(net.minecraft.world.item.DiggerItem.createAttributes(t, 1.5f, -3.0f)));
            case HOE -> new HoeItem(t, p.attributes(net.minecraft.world.item.DiggerItem.createAttributes(t, -2.0f, -1.0f)));
        };
    }

    static Tier tier(ToolTier tier) {
        switch (tier.name()) {
            case "wood": return Tiers.WOOD;
            case "stone": return Tiers.STONE;
            case "gold": return Tiers.GOLD;
            case "diamond": return Tiers.DIAMOND;
            case "netherite": return Tiers.NETHERITE;
            default: return Tiers.IRON; // iron and copper
        }
    }

    static net.minecraft.core.Holder<net.minecraft.world.item.ArmorMaterial> armorMaterial(ArmorMaterial m) {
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

    /** The vanilla durability multiplier of each armour material (as in {@code Items}). */
    static int durabilityFactor(ArmorMaterial m) {
        switch (m.name()) {
            case "leather": return 5;
            case "chain": return 15;
            case "gold": return 7;
            case "diamond": return 33;
            case "netherite": return 37;
            case "turtle": return 25;
            default: return 15;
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
