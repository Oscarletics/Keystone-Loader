package dev.keystone.api.data;

import dev.keystone.api.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An advancement registered from code; see {@link Advancements}. All criteria must be met (vanilla's default).
 * <pre>{@code
 * AdvancementDefinition.builder().parent("minecraft:story/root").icon("glowberries:glow_pie")
 *     .title("Glowing Gourmet").description("Bake a glow pie").hasItem("pie", "glowberries:glow_pie").rewardExperience(10).build()
 * }</pre>
 */
public final class AdvancementDefinition {
    /** The frame drawn around the icon. */
    public enum Frame { /** normal */ TASK, /** rounded */ GOAL, /** spiky; plays the challenge sound */ CHALLENGE }

    /** A criterion: a vanilla trigger plus what it needs. */
    public static final class Criterion {
        /** The supported triggers. */
        public enum Kind { /** player has the item (inventory_changed) */ HAS_ITEM, /** only granted from code */ IMPOSSIBLE, /** granted on the first tick a player is online */ TICK }
        private final Kind kind; private final String value;
        Criterion(Kind kind, String value) { this.kind = kind; this.value = value; }
        /** @return the trigger */ public Kind kind() { return kind; }
        /** @return the item id or {@code #tag} for {@link Kind#HAS_ITEM}, else null */ public String value() { return value; }
    }

    private final String parent, icon, title, titleKey, description, descriptionKey, background;
    private final Frame frame;
    private final boolean toast, announce, hidden;
    private final Map<String, Criterion> criteria;
    private final int rewardExperience;
    private final List<String> rewardRecipes;
    private final String rewardLoot;

    private AdvancementDefinition(Builder b) {
        parent = b.parent; icon = b.icon; title = b.title; titleKey = b.titleKey; description = b.description; descriptionKey = b.descriptionKey;
        background = b.background; frame = b.frame; toast = b.toast; announce = b.announce; hidden = b.hidden;
        criteria = Collections.unmodifiableMap(new LinkedHashMap<String, Criterion>(b.criteria));
        rewardExperience = b.rewardExperience; rewardRecipes = Collections.unmodifiableList(new ArrayList<String>(b.rewardRecipes)); rewardLoot = b.rewardLoot;
    }

    /** @return a builder */ public static Builder builder() { return new Builder(); }
    /** @return parent advancement id, or null for a new tab (root) */ public String parent() { return parent; }
    /** @return icon item id */ public String icon() { return icon; }
    /** @return literal title, or null */ public String title() { return title; }
    /** @return title translation key, or null */ public String titleKey() { return titleKey; }
    /** @return literal description, or null */ public String description() { return description; }
    /** @return description translation key, or null */ public String descriptionKey() { return descriptionKey; }
    /** @return tab background texture (roots only), in 26.x form such as {@code minecraft:gui/advancements/backgrounds/stone} */ public String background() { return background; }
    /** @return the frame */ public Frame frame() { return frame; }
    /** @return whether a toast pops up */ public boolean toast() { return toast; }
    /** @return whether chat announces it */ public boolean announce() { return announce; }
    /** @return whether it is hidden until earned */ public boolean hidden() { return hidden; }
    /** @return criteria by name */ public Map<String, Criterion> criteria() { return criteria; }
    /** @return experience reward */ public int rewardExperience() { return rewardExperience; }
    /** @return recipe ids unlocked as reward */ public List<String> rewardRecipes() { return rewardRecipes; }
    /** @return loot table id rolled as reward, or null */ public String rewardLoot() { return rewardLoot; }

    /** Builder; {@link #icon}, a title and at least one criterion are required. */
    public static final class Builder {
        private String parent, icon, title, titleKey, description = "", descriptionKey, background;
        private Frame frame = Frame.TASK;
        private boolean toast = true, announce = true, hidden;
        private final Map<String, Criterion> criteria = new LinkedHashMap<String, Criterion>();
        private int rewardExperience;
        private final List<String> rewardRecipes = new ArrayList<String>();
        private String rewardLoot;
        private Builder() {}
        /** @param id parent advancement (omit for a root, which starts a new tab) @return this */ public Builder parent(String id) { parent = Identifier.parse(id).toString(); return this; }
        /** @param item icon item id @return this */ public Builder icon(String item) { icon = Recipes.checkItem(item); return this; }
        /** @param text literal title @return this */ public Builder title(String text) { title = text; titleKey = null; return this; }
        /** @param key title translation key (from a lang file) @return this */ public Builder titleKey(String key) { titleKey = key; title = null; return this; }
        /** @param text literal description @return this */ public Builder description(String text) { description = text; descriptionKey = null; return this; }
        /** @param key description translation key @return this */ public Builder descriptionKey(String key) { descriptionKey = key; description = null; return this; }
        /** @param texture root tab background, e.g. {@code minecraft:gui/advancements/backgrounds/stone} @return this */ public Builder background(String texture) { background = Identifier.parse(texture).toString(); return this; }
        /** @param f frame @return this */ public Builder frame(Frame f) { frame = f; return this; }
        /** @param show whether to show a toast @return this */ public Builder toast(boolean show) { toast = show; return this; }
        /** @param show whether to announce in chat @return this */ public Builder announce(boolean show) { announce = show; return this; }
        /** @param h whether hidden until earned @return this */ public Builder hidden(boolean h) { hidden = h; return this; }
        /**
         * Criterion: the player has the item in their inventory.
         * @param name criterion name
         * @param item item id or {@code #tag}
         * @return this
         */
        public Builder hasItem(String name, String item) { criteria.put(name, new Criterion(Criterion.Kind.HAS_ITEM, Recipes.checkIngredient(item))); return this; }
        /** Criterion only met by {@link Advancements#grant}. @param name criterion name @return this */
        public Builder impossible(String name) { criteria.put(name, new Criterion(Criterion.Kind.IMPOSSIBLE, null)); return this; }
        /** Criterion met as soon as a player is online. @param name criterion name @return this */
        public Builder onJoin(String name) { criteria.put(name, new Criterion(Criterion.Kind.TICK, null)); return this; }
        /** @param xp experience reward @return this */ public Builder rewardExperience(int xp) { rewardExperience = xp; return this; }
        /** @param recipe recipe id to unlock @return this */ public Builder rewardRecipe(String recipe) { rewardRecipes.add(Identifier.parse(recipe).toString()); return this; }
        /** @param table loot table id to roll for the player @return this */ public Builder rewardLoot(String table) { rewardLoot = Identifier.parse(table).toString(); return this; }
        /** @return the definition */
        public AdvancementDefinition build() {
            if (icon == null) throw new IllegalStateException("an advancement needs an icon");
            if (title == null && titleKey == null) throw new IllegalStateException("an advancement needs a title");
            if (criteria.isEmpty()) throw new IllegalStateException("an advancement needs at least one criterion");
            if (parent == null && background == null) background = "minecraft:gui/advancements/backgrounds/stone";
            return new AdvancementDefinition(this);
        }
    }
}
