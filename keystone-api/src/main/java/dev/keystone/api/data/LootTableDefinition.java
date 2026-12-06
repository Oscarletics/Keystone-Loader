package dev.keystone.api.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A loot table built from {@link LootPool}s; see {@link LootTables}. */
public final class LootTableDefinition {
    /** What the table is for (sets the vanilla table type). */
    public enum Kind {
        /** block drops */ BLOCK,
        /** entity drops */ ENTITY,
        /** chest contents */ CHEST,
        /** fishing, gifts, anything else */ GENERIC
    }
    private final Kind kind;
    private final List<LootPool> pools = new ArrayList<LootPool>();

    private LootTableDefinition(Kind kind) { this.kind = kind; }
    /** @param kind table type @return an empty table */
    public static LootTableDefinition of(Kind kind) { return new LootTableDefinition(kind); }
    /** @param pool a pool to add @return this */
    public LootTableDefinition pool(LootPool pool) { pool.check(); pools.add(pool); return this; }
    /** @return the kind */ public Kind kind() { return kind; }
    /** @return the pools */ public List<LootPool> pools() { return Collections.unmodifiableList(pools); }
}
