package dev.keystone.api.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Adds entries to block, item, entity, biome and enchantment tags from code, and checks tag membership at runtime.
 * Entries are ids or other tags ({@code #minecraft:logs}). Several mods (or calls) adding to one tag merge, and
 * vanilla's entries are kept, as with data-pack tag files.
 * <pre>{@code
 * Tags.add(TagType.ITEM, Identifier.parse("minecraft:piglin_loved"), "glowberries:glow_pie");
 * boolean b = Tags.contains(TagType.ITEM, Identifier.parse("minecraft:piglin_loved"), Identifier.parse("glowberries:glow_pie"));
 * }</pre>
 */
public final class Tags {
    private Tags() {}

    /** One {@code add} call. */
    public static final class Entry {
        private final TagType type; private final Identifier tag; private final List<String> values;
        Entry(TagType type, Identifier tag, List<String> values) { this.type = type; this.tag = tag; this.values = Collections.unmodifiableList(values); }
        /** @return the registry */ public TagType type() { return type; }
        /** @return the tag id */ public Identifier tag() { return tag; }
        /** @return ids and {@code #tags} */ public List<String> values() { return values; }
    }

    /**
     * Adds entries to a tag (call during mod init).
     * @param type which registry's tag
     * @param tag the tag id
     * @param values ids or {@code #tags}
     */
    public static void add(TagType type, Identifier tag, String... values) {
        if (type == null || tag == null) throw new IllegalArgumentException("tag type and id are required");
        if (values.length == 0) throw new IllegalArgumentException("Tags.add(" + tag + ") needs at least one value");
        List<String> v = new ArrayList<String>();
        for (String s : values) v.add(Recipes.checkIngredient(s));
        GeneratedData.addTag(new Entry(type, tag, v));
    }

    /**
     * Whether an entry is in a tag, as the running game currently sees it (tags load with data packs, so call this once a
     * world or server is running). Biome and enchantment tags need a world.
     * @param type the registry
     * @param tag the tag id
     * @param entry the entry id
     * @return whether the entry is in the tag
     */
    public static boolean contains(TagType type, Identifier tag, Identifier entry) { return KeystoneRuntime.get().isInTag(type, tag, entry); }
}
