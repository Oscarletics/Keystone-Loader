package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Which biomes a modification or feature applies to: biome ids and {@code #biome_tags}, minus exclusions.
 * <pre>{@code
 * BiomeSelector.overworld().excluding("minecraft:desert");
 * BiomeSelector.of("minecraft:plains", "#minecraft:is_forest");
 * }</pre>
 */
public final class BiomeSelector {
    private final List<String> include, exclude;
    private final boolean all;

    private BiomeSelector(boolean all, List<String> include, List<String> exclude) {
        this.all = all; this.include = Collections.unmodifiableList(include); this.exclude = Collections.unmodifiableList(exclude);
    }

    /** @return every biome */ public static BiomeSelector all() { return new BiomeSelector(true, new ArrayList<String>(), new ArrayList<String>()); }
    /** @return overworld biomes ({@code #minecraft:is_overworld}) */ public static BiomeSelector overworld() { return of("#minecraft:is_overworld"); }
    /** @return nether biomes ({@code #minecraft:is_nether}) */ public static BiomeSelector nether() { return of("#minecraft:is_nether"); }
    /** @return end biomes ({@code #minecraft:is_end}) */ public static BiomeSelector end() { return of("#minecraft:is_end"); }

    /**
     * @param biomes biome ids and {@code #tags}
     * @return a selector matching any of them
     */
    public static BiomeSelector of(String... biomes) {
        if (biomes.length == 0) throw new IllegalArgumentException("name at least one biome or #tag (or use all())");
        return new BiomeSelector(false, norm(biomes), new ArrayList<String>());
    }

    /**
     * @param biomes biome ids and {@code #tags} to leave out
     * @return a new selector
     */
    public BiomeSelector excluding(String... biomes) {
        List<String> ex = new ArrayList<String>(exclude); ex.addAll(norm(biomes));
        return new BiomeSelector(all, new ArrayList<String>(include), ex);
    }

    /** @return whether it starts from every biome */ public boolean isAll() { return all; }
    /** @return included ids and {@code #tags} */ public List<String> includes() { return include; }
    /** @return excluded ids and {@code #tags} */ public List<String> excludes() { return exclude; }

    /**
     * Tests a biome given its id and a tag check (used by adapters).
     * @param biome the biome id
     * @param inTag answers whether the biome is in a tag
     * @return whether the selector matches
     */
    public boolean matches(Identifier biome, java.util.function.Predicate<Identifier> inTag) {
        boolean in = all;
        for (String s : include) if (one(s, biome, inTag)) { in = true; break; }
        if (!in) return false;
        for (String s : exclude) if (one(s, biome, inTag)) return false;
        return true;
    }

    private static boolean one(String s, Identifier biome, java.util.function.Predicate<Identifier> inTag) {
        return s.startsWith("#") ? inTag.test(Identifier.parse(s.substring(1))) : Identifier.parse(s).equals(biome);
    }

    private static List<String> norm(String[] in) {
        List<String> out = new ArrayList<String>();
        for (String s : in) {
            if (s == null || s.isEmpty()) throw new IllegalArgumentException("empty biome");
            out.add(s.startsWith("#") ? "#" + Identifier.parse(s.substring(1)) : Identifier.parse(s).toString());
        }
        return out;
    }

    @Override public String toString() { return (all ? "all" : include.toString()) + (exclude.isEmpty() ? "" : " except " + exclude); }
}
