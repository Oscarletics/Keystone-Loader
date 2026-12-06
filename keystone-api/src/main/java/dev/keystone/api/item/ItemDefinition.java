package dev.keystone.api.item;

import dev.keystone.api.Identifier;

/** Version-independent description of a new item. */
public final class ItemDefinition {
    private final int maxStack; private final Food food; private final Identifier tab; private final int durability;
    private final ToolType toolType; private final ToolTier toolTier;
    private final ArmorSlot armorSlot; private final ArmorMaterial armorMaterial;
    private ItemDefinition(Builder b) {
        maxStack = b.maxStack; food = b.food; tab = b.tab; durability = b.durability;
        toolType = b.toolType; toolTier = b.toolTier; armorSlot = b.armorSlot; armorMaterial = b.armorMaterial;
    }
    /**
     * @return builder
     */ public static Builder builder() { return new Builder(); }
    /**
     * @return max stack
     */ public int maxStack() { return maxStack; }
    /**
     * @return food or null
     */ public Food food() { return food; }
    /**
     * @return creative tab
     */ public Identifier tab() { return tab; }
    /**
     * @return durability, 0 if none (the adapter may still apply the tool/armour default)
     */ public int durability() { return durability; }
    /**
     * @return tool type, or null
     */ public ToolType toolType() { return toolType; }
    /**
     * @return tool tier, or null
     */ public ToolTier toolTier() { return toolTier; }
    /**
     * @return armour slot, or null
     */ public ArmorSlot armorSlot() { return armorSlot; }
    /**
     * @return armour material, or null
     */ public ArmorMaterial armorMaterial() { return armorMaterial; }
    /** Builder. */
    public static final class Builder {
        private int maxStack = 64; private Food food; private Identifier tab = CreativeTabs.MISC; private int durability;
        private ToolType toolType; private ToolTier toolTier;
        private ArmorSlot armorSlot; private ArmorMaterial armorMaterial;
        private Builder() {}
        /**
         * @param n 1-64
         * @return this
         */
        public Builder maxStack(int n) { if (n < 1 || n > 64) throw new IllegalArgumentException("maxStack must be 1-64"); maxStack = n; return this; }
        /**
         * @param f food
         * @return this
         */ public Builder food(Food f) { food = f; return this; }
        /**
         * @param t tab id
         * @return this
         */ public Builder tab(Identifier t) { tab = t; return this; }
        /**
         * @param d durability (forces stack size 1)
         * @return this
         */ public Builder durability(int d) { if (d < 0) throw new IllegalArgumentException("durability"); durability = d; maxStack = 1; return this; }
        /**
         * Marks this item as a tool of the given type and tier (forces stack size 1).
         * @param type tool type
         * @param tier tool tier
         * @return this
         */
        public Builder tool(ToolType type, ToolTier tier) {
            if (type == null || tier == null) throw new IllegalArgumentException("tool type and tier are required");
            if (armorSlot != null) throw new IllegalStateException("an item cannot be both a tool and armour");
            toolType = type; toolTier = tier; maxStack = 1; return this;
        }
        /**
         * Marks this item as armour for the given slot and material (forces stack size 1).
         * @param slot armour slot
         * @param material armour material
         * @return this
         */
        public Builder armor(ArmorSlot slot, ArmorMaterial material) {
            if (slot == null || material == null) throw new IllegalArgumentException("armour slot and material are required");
            if (toolType != null) throw new IllegalStateException("an item cannot be both a tool and armour");
            armorSlot = slot; armorMaterial = material; maxStack = 1; return this;
        }
        /**
         * @return definition
         */ public ItemDefinition build() { return new ItemDefinition(this); }
    }
}
