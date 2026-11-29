package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** neoforge:loot_table_id: the table being rolled has this id (known to Keystone while global loot modifiers run). */
public class LootTableIdCondition implements LootItemCondition {
    public static final MapCodec<LootTableIdCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Identifier.CODEC.fieldOf("loot_table_id").forGetter(c -> c.targetLootTableId)).apply(i, LootTableIdCondition::new));
    public static final Identifier UNKNOWN_LOOT_TABLE = Identifier.fromNamespaceAndPath("neoforge", "unknown_loot_table");
    private final Identifier targetLootTableId;
    private LootTableIdCondition(Identifier id) { targetLootTableId = id; }
    @Override public MapCodec<? extends LootItemCondition> codec() { return CODEC; }
    @Override public boolean test(LootContext ctx) { return targetLootTableId.equals(dev.keystone.compat.neoforge.GlobalLoot.currentTable()); }
    public static Builder builder(Identifier id) { return new Builder(id); }
    public static class Builder implements LootItemCondition.Builder {
        private final Identifier id;
        public Builder(Identifier id) { this.id = id; }
        @Override public LootItemCondition build() { return new LootTableIdCondition(id); }
    }
}
