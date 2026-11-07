package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/** neoforge:loot_table_id: the table being rolled has this id (known to Keystone while global loot modifiers run). */
public class LootTableIdCondition implements LootItemCondition {
    public static final MapCodec<LootTableIdCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ResourceLocation.CODEC.fieldOf("loot_table_id").forGetter(c -> c.targetLootTableId)).apply(i, LootTableIdCondition::new));
    public static final LootItemConditionType LOOT_TABLE_ID = new LootItemConditionType(CODEC);
    public static final ResourceLocation UNKNOWN_LOOT_TABLE = ResourceLocation.fromNamespaceAndPath("neoforge", "unknown_loot_table");
    private final ResourceLocation targetLootTableId;
    private LootTableIdCondition(ResourceLocation id) { targetLootTableId = id; }
    @Override public LootItemConditionType getType() { return LOOT_TABLE_ID; }
    @Override public boolean test(LootContext ctx) { return targetLootTableId.equals(dev.keystone.compat.neoforge.GlobalLoot.currentTable()); }
    public static Builder builder(ResourceLocation id) { return new Builder(id); }
    public static class Builder implements LootItemCondition.Builder {
        private final ResourceLocation id;
        public Builder(ResourceLocation id) { this.id = id; }
        @Override public LootItemCondition build() { return new LootTableIdCondition(id); }
    }
}
