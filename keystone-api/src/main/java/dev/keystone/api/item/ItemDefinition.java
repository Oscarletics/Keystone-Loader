package dev.keystone.api.item;

import dev.keystone.api.Identifier;

/** Version-independent description of a new item. */
public final class ItemDefinition {
    private final int maxStack; private final Food food; private final Identifier tab; private final int durability;
    private ItemDefinition(Builder b) { maxStack = b.maxStack; food = b.food; tab = b.tab; durability = b.durability; }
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
     * @return durability, 0 if none
     */ public int durability() { return durability; }
    /** Builder. */
    public static final class Builder {
        private int maxStack = 64; private Food food; private Identifier tab = CreativeTabs.MISC; private int durability;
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
         */ public Builder durability(int d) { durability = d; maxStack = 1; return this; }
        /**
         * @return definition
         */ public ItemDefinition build() { return new ItemDefinition(this); }
    }
}
