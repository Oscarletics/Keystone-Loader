package dev.keystone.adapter.v26;

import dev.keystone.api.item.ArmorMaterial;
import dev.keystone.api.item.ArmorSlot;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.item.ToolTier;
import dev.keystone.api.item.ToolType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

/** Builds tool and armour items on 26.x ({@code Item.Properties.sword}/{@code humanoidArmor}). */
final class Equipment26 {
    private Equipment26() {}

    static Item create(Item.Properties p, ItemDefinition d) {
        if (d.toolType() != null) applyTool(p, d);
        else if (d.armorSlot() != null) p.humanoidArmor(armorMaterial(d.armorMaterial()), armorType(d.armorSlot()));
        if (d.durability() > 0) p.durability(d.durability());
        return new Item(p);
    }

    private static void applyTool(Item.Properties p, ItemDefinition d) {
        ToolMaterial mat = toolMaterial(d.toolTier());
        switch (d.toolType()) {
            case SWORD -> p.sword(mat, 3.0f, -2.4f);
            case PICKAXE -> p.pickaxe(mat, 1.0f, -2.8f);
            case AXE -> p.axe(mat, 6.0f, -3.1f);
            case SHOVEL -> p.shovel(mat, 1.5f, -3.0f);
            case HOE -> p.hoe(mat, -2.0f, -1.0f);
        }
    }

    static ToolMaterial toolMaterial(ToolTier tier) {
        switch (tier.name()) {
            case "wood": return ToolMaterial.WOOD;
            case "stone": return ToolMaterial.STONE;
            case "gold": return ToolMaterial.GOLD;
            case "diamond": return ToolMaterial.DIAMOND;
            case "netherite": return ToolMaterial.NETHERITE;
            case "copper": return ToolMaterial.COPPER;
            default: return ToolMaterial.IRON;
        }
    }

    static net.minecraft.world.item.equipment.ArmorMaterial armorMaterial(ArmorMaterial m) {
        switch (m.name()) {
            case "leather": return ArmorMaterials.LEATHER;
            case "chain": return ArmorMaterials.CHAINMAIL;
            case "gold": return ArmorMaterials.GOLD;
            case "diamond": return ArmorMaterials.DIAMOND;
            case "netherite": return ArmorMaterials.NETHERITE;
            case "turtle": return ArmorMaterials.TURTLE_SCUTE;
            case "copper": return ArmorMaterials.COPPER;
            default: return ArmorMaterials.IRON;
        }
    }

    static ArmorType armorType(ArmorSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorType.HELMET;
            case CHEST -> ArmorType.CHESTPLATE;
            case LEGS -> ArmorType.LEGGINGS;
            case FEET -> ArmorType.BOOTS;
        };
    }
}
