package dev.keystone.api.data;

import dev.keystone.api.Identifier;

import java.util.Collections;

/**
 * Registers recipes from code (crafting, cooking, stonecutting). Call during mod init. Keystone writes each recipe into
 * a generated data pack in the running game's format (1.20.1 {@code recipes/}, 1.21+ {@code recipe/}, 26.x string
 * ingredients), so recipes need no per-version JSON.
 * <pre>{@code
 * Recipes.shaped(ctx.id("glow_torch")).pattern("G", "S").key('G', "glowberries:glow_pie").key('S', "minecraft:stick")
 *        .result("minecraft:torch", 4).register();
 * Recipes.smelting(ctx.id("glass_from_pie"), "glowberries:glow_pie", "minecraft:glass", 0.1f, 200);
 * }</pre>
 */
public final class Recipes {
    private Recipes() {}

    /** @param id recipe id @return a shaped crafting builder */
    public static RecipeDefinition.Builder shaped(Identifier id) { return new RecipeDefinition.Builder(id, RecipeDefinition.Type.SHAPED); }
    /** @param id recipe id @return a shapeless crafting builder */
    public static RecipeDefinition.Builder shapeless(Identifier id) { return new RecipeDefinition.Builder(id, RecipeDefinition.Type.SHAPELESS); }

    /**
     * Registers a furnace recipe.
     * @param id recipe id
     * @param ingredient item id or {@code #tag}
     * @param result result item id
     * @param experience experience awarded
     * @param cookingTicks cooking time (vanilla furnace: 200)
     * @return the definition
     */
    public static RecipeDefinition smelting(Identifier id, String ingredient, String result, float experience, int cookingTicks) {
        return cooking(id, RecipeDefinition.Type.SMELTING, ingredient, result, experience, cookingTicks);
    }
    /** Blast furnace recipe; see {@link #smelting}. @param id id @param ingredient ingredient @param result result @param experience xp @param cookingTicks ticks (vanilla: 100) @return the definition */
    public static RecipeDefinition blasting(Identifier id, String ingredient, String result, float experience, int cookingTicks) {
        return cooking(id, RecipeDefinition.Type.BLASTING, ingredient, result, experience, cookingTicks);
    }
    /** Smoker recipe; see {@link #smelting}. @param id id @param ingredient ingredient @param result result @param experience xp @param cookingTicks ticks (vanilla: 100) @return the definition */
    public static RecipeDefinition smoking(Identifier id, String ingredient, String result, float experience, int cookingTicks) {
        return cooking(id, RecipeDefinition.Type.SMOKING, ingredient, result, experience, cookingTicks);
    }
    /** Campfire recipe; see {@link #smelting}. @param id id @param ingredient ingredient @param result result @param experience xp @param cookingTicks ticks (vanilla: 600) @return the definition */
    public static RecipeDefinition campfire(Identifier id, String ingredient, String result, float experience, int cookingTicks) {
        return cooking(id, RecipeDefinition.Type.CAMPFIRE, ingredient, result, experience, cookingTicks);
    }

    /**
     * Registers a stonecutter recipe.
     * @param id recipe id
     * @param ingredient item id or {@code #tag}
     * @param result result item id
     * @param count result count
     * @return the definition
     */
    public static RecipeDefinition stonecutting(Identifier id, String ingredient, String result, int count) {
        return GeneratedData.addRecipe(new RecipeDefinition(id, RecipeDefinition.Type.STONECUTTING, Collections.<String>emptyList(),
                Collections.<Character, String>emptyMap(), Collections.singletonList(checkIngredient(ingredient)), checkItem(result), count, 0, 0, null));
    }

    private static RecipeDefinition cooking(Identifier id, RecipeDefinition.Type type, String ingredient, String result, float xp, int ticks) {
        if (ticks < 1) throw new IllegalArgumentException("cooking time must be positive");
        return GeneratedData.addRecipe(new RecipeDefinition(id, type, Collections.<String>emptyList(), Collections.<Character, String>emptyMap(),
                Collections.singletonList(checkIngredient(ingredient)), checkItem(result), 1, xp, ticks, null));
    }

    static String checkIngredient(String s) {
        if (s == null || s.isEmpty()) throw new IllegalArgumentException("empty ingredient");
        Identifier.parse(s.startsWith("#") ? s.substring(1) : s);
        return s.indexOf(':') < 0 ? (s.startsWith("#") ? "#minecraft:" + s.substring(1) : "minecraft:" + s) : s;
    }
    static String checkItem(String s) {
        if (s == null || s.isEmpty() || s.startsWith("#")) throw new IllegalArgumentException("expected an item id, got " + s);
        return Identifier.parse(s).toString();
    }
}
