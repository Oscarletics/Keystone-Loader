package dev.keystone.api.data;

/** The registries {@link Tags} can add to. */
public enum TagType {
    /** block tags ({@code data/<ns>/tags/block}) */ BLOCK,
    /** item tags */ ITEM,
    /** entity type tags */ ENTITY_TYPE,
    /** biome tags ({@code tags/worldgen/biome}) */ BIOME,
    /** enchantment tags (data-driven on 1.21+; on 1.20.1 they load but vanilla reads none) */ ENCHANTMENT
}
