package dev.keystone.api.data;

import dev.keystone.api.Identifier;

/**
 * Registers loot tables from code and adds pools to existing tables (vanilla chests, other mods' drops). Call during
 * mod init. Tables are written in the running game's format.
 * <pre>{@code
 * LootTables.blockDropsSelf(Identifier.parse("glowberries:glow_lamp"));
 * LootTables.entityDrops(Identifier.parse("glowberries:glow_mite"), "minecraft:glow_berries", 0, 2);
 * LootTables.inject(Identifier.parse("minecraft:chests/simple_dungeon"), LootPool.rolls(1).item("glowberries:glow_pie", 1, 1, 3));
 * }</pre>
 */
public final class LootTables {
    private LootTables() {}

    /**
     * Registers (or replaces) a whole table.
     * @param table table id, e.g. {@code glowberries:chests/hut}
     * @param definition the table
     */
    public static void register(Identifier table, LootTableDefinition definition) {
        if (definition.pools().isEmpty()) throw new IllegalArgumentException("loot table " + table + " has no pools");
        GeneratedData.addLootTable(table, definition);
    }

    /**
     * The block drops itself (if it survives the explosion that broke it). Table id {@code <ns>:blocks/<path>}.
     * @param block the block id
     */
    public static void blockDropsSelf(Identifier block) {
        register(Identifier.of(block.namespace(), "blocks/" + block.path()),
                LootTableDefinition.of(LootTableDefinition.Kind.BLOCK).pool(LootPool.rolls(1).item(block.toString()).survivesExplosion()));
    }

    /**
     * The block drops something else.
     * @param block the block id
     * @param item dropped item id
     * @param min minimum count
     * @param max maximum count
     */
    public static void blockDrops(Identifier block, String item, int min, int max) {
        register(Identifier.of(block.namespace(), "blocks/" + block.path()),
                LootTableDefinition.of(LootTableDefinition.Kind.BLOCK).pool(LootPool.rolls(1).item(item, 1, min, max).survivesExplosion()));
    }

    /**
     * What an entity drops when it dies. Table id {@code <ns>:entities/<path>} (Keystone mobs use it automatically).
     * @param entity the entity type id
     * @param item dropped item id
     * @param min minimum count
     * @param max maximum count
     */
    public static void entityDrops(Identifier entity, String item, int min, int max) {
        register(Identifier.of(entity.namespace(), "entities/" + entity.path()),
                LootTableDefinition.of(LootTableDefinition.Kind.ENTITY).pool(LootPool.rolls(1).item(item, 1, min, max)));
    }

    /**
     * Adds a pool to an existing table (from vanilla or a mod jar), keeping its own pools.
     * @param table the existing table id, e.g. {@code minecraft:chests/simple_dungeon}
     * @param pool the extra pool
     */
    public static void inject(Identifier table, LootPool pool) { pool.check(); GeneratedData.addLootInjection(table, pool); }
}
