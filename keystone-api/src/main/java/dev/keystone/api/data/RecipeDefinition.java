package dev.keystone.api.data;

import dev.keystone.api.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A recipe registered from code. Keystone writes it into a generated data pack in the running game's own format, so the
 * same definition works on every supported version. Ingredients are item ids ({@code minecraft:stick}) or item tags
 * ({@code #minecraft:planks}). Build one with {@link Recipes}.
 */
public final class RecipeDefinition {
    /** The recipe kind. */
    public enum Type {
        /** crafting table, fixed pattern */ SHAPED,
        /** crafting table, any arrangement */ SHAPELESS,
        /** furnace */ SMELTING,
        /** blast furnace */ BLASTING,
        /** smoker */ SMOKING,
        /** campfire */ CAMPFIRE,
        /** stonecutter */ STONECUTTING
    }

    private final Identifier id;
    private final Type type;
    private final List<String> pattern;
    private final Map<Character, String> keys;
    private final List<String> ingredients;
    private final String result;
    private final int count;
    private final float experience;
    private final int cookingTime;
    private final String group;

    RecipeDefinition(Identifier id, Type type, List<String> pattern, Map<Character, String> keys, List<String> ingredients,
                     String result, int count, float experience, int cookingTime, String group) {
        if (id == null) throw new IllegalArgumentException("recipe id is required");
        if (result == null || result.isEmpty()) throw new IllegalArgumentException("recipe " + id + " has no result");
        if (count < 1 || count > 99) throw new IllegalArgumentException("recipe " + id + ": count must be 1-99");
        this.id = id; this.type = type;
        this.pattern = Collections.unmodifiableList(new ArrayList<String>(pattern));
        this.keys = Collections.unmodifiableMap(new LinkedHashMap<Character, String>(keys));
        this.ingredients = Collections.unmodifiableList(new ArrayList<String>(ingredients));
        this.result = result; this.count = count; this.experience = experience; this.cookingTime = cookingTime; this.group = group;
    }

    /** @return the recipe id */ public Identifier id() { return id; }
    /** @return the kind */ public Type type() { return type; }
    /** @return shaped rows (empty for other kinds) */ public List<String> pattern() { return pattern; }
    /** @return shaped pattern keys */ public Map<Character, String> keys() { return keys; }
    /** @return shapeless ingredients, or the single ingredient of cooking and stonecutting recipes */ public List<String> ingredients() { return ingredients; }
    /** @return result item id */ public String result() { return result; }
    /** @return result count */ public int count() { return count; }
    /** @return experience for cooking recipes */ public float experience() { return experience; }
    /** @return cooking time in ticks */ public int cookingTime() { return cookingTime; }
    /** @return recipe book group, or null */ public String group() { return group; }

    /** Builder for crafting recipes. */
    public static final class Builder {
        private final Identifier id; private final Type type;
        private final List<String> pattern = new ArrayList<String>();
        private final Map<Character, String> keys = new LinkedHashMap<Character, String>();
        private final List<String> ingredients = new ArrayList<String>();
        private String result; private int count = 1; private String group;

        Builder(Identifier id, Type type) { this.id = id; this.type = type; }

        /**
         * Shaped only: the rows of the grid (1 to 3 rows of 1 to 3 characters; a space is an empty slot).
         * @param rows the rows
         * @return this
         */
        public Builder pattern(String... rows) {
            if (type != Type.SHAPED) throw new IllegalStateException("pattern() is only for shaped recipes");
            if (rows.length < 1 || rows.length > 3) throw new IllegalArgumentException("a pattern has 1 to 3 rows");
            for (String r : rows) if (r.length() < 1 || r.length() > 3) throw new IllegalArgumentException("pattern rows are 1 to 3 characters");
            pattern.clear(); java.util.Collections.addAll(pattern, rows); return this;
        }
        /**
         * Shaped only: what a pattern character stands for.
         * @param symbol the character
         * @param ingredient item id or {@code #tag}
         * @return this
         */
        public Builder key(char symbol, String ingredient) {
            if (type != Type.SHAPED) throw new IllegalStateException("key() is only for shaped recipes");
            if (symbol == ' ') throw new IllegalArgumentException("space is the empty slot");
            keys.put(symbol, Recipes.checkIngredient(ingredient)); return this;
        }
        /**
         * Shapeless only: adds one ingredient (call again for duplicates).
         * @param ingredient item id or {@code #tag}
         * @return this
         */
        public Builder ingredient(String ingredient) {
            if (type != Type.SHAPELESS) throw new IllegalStateException("ingredient() is only for shapeless recipes");
            if (ingredients.size() >= 9) throw new IllegalArgumentException("a shapeless recipe has at most 9 ingredients");
            ingredients.add(Recipes.checkIngredient(ingredient)); return this;
        }
        /**
         * @param item result item id
         * @param count result count
         * @return this
         */
        public Builder result(String item, int count) { this.result = Recipes.checkItem(item); this.count = count; return this; }
        /** @param item result item id @return this */ public Builder result(String item) { return result(item, 1); }
        /** @param group recipe book group @return this */ public Builder group(String group) { this.group = group; return this; }

        /** @return the definition, without registering it */
        public RecipeDefinition build() {
            if (type == Type.SHAPED) {
                if (pattern.isEmpty()) throw new IllegalStateException("shaped recipe " + id + " has no pattern");
                for (String row : pattern) for (char c : row.toCharArray())
                    if (c != ' ' && !keys.containsKey(c)) throw new IllegalStateException("shaped recipe " + id + ": pattern symbol '" + c + "' has no key");
            }
            if (type == Type.SHAPELESS && ingredients.isEmpty()) throw new IllegalStateException("shapeless recipe " + id + " has no ingredients");
            return new RecipeDefinition(id, type, pattern, keys, ingredients, result, count, 0, 0, group);
        }
        /** Builds and registers the recipe. @return the definition */
        public RecipeDefinition register() { return GeneratedData.addRecipe(build()); }
    }
}
