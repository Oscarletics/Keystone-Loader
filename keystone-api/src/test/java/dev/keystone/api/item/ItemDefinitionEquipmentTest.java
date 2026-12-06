package dev.keystone.api.item;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ItemDefinitionEquipmentTest {
    @Test void toolForcesStack1() {
        ItemDefinition d = ItemDefinition.builder().tool(ToolType.SWORD, ToolTier.IRON).tab(CreativeTabs.COMBAT).build();
        assertEquals(1, d.maxStack());
        assertEquals(ToolType.SWORD, d.toolType());
        assertEquals(ToolTier.IRON, d.toolTier());
        assertNull(d.armorSlot());
    }
    @Test void armorForcesStack1() {
        ItemDefinition d = ItemDefinition.builder().armor(ArmorSlot.HEAD, ArmorMaterial.IRON).tab(CreativeTabs.COMBAT).build();
        assertEquals(1, d.maxStack());
        assertEquals(ArmorSlot.HEAD, d.armorSlot());
        assertEquals(ArmorMaterial.IRON, d.armorMaterial());
        assertNull(d.toolType());
    }
    @Test void cannotBeBothToolAndArmor() {
        assertThrows(IllegalStateException.class, () ->
                ItemDefinition.builder().tool(ToolType.AXE, ToolTier.GOLD).armor(ArmorSlot.CHEST, ArmorMaterial.GOLD));
        assertThrows(IllegalStateException.class, () ->
                ItemDefinition.builder().armor(ArmorSlot.CHEST, ArmorMaterial.GOLD).tool(ToolType.AXE, ToolTier.GOLD));
    }
    @Test void tierAndMaterialNames() {
        assertEquals(ToolTier.DIAMOND, ToolTier.of("Diamond"));
        assertEquals(ArmorMaterial.CHAIN, ArmorMaterial.of("chainmail"));
        assertThrows(IllegalArgumentException.class, () -> ToolTier.of("plastic"));
    }
}
