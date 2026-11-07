package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** neoforge:add_table: also rolls another loot table. */
public class AddTableLootModifier extends LootModifier {
    public static final MapCodec<AddTableLootModifier> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            IGlobalLootModifier.LOOT_CONDITIONS_CODEC.fieldOf("conditions").forGetter(g -> g.conditions),
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("table").forGetter(AddTableLootModifier::table)).apply(i, AddTableLootModifier::new));
    private final ResourceKey<LootTable> table;
    public AddTableLootModifier(LootItemCondition[] conditionsIn, ResourceKey<LootTable> table) { super(conditionsIn); this.table = table; }
    public ResourceKey<LootTable> table() { return table; }
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        ctx.getResolver().get(Registries.LOOT_TABLE, table).ifPresent(t -> t.value().getRandomItemsRaw(ctx, LootTable.createStackSplitter(ctx.getLevel(), loot::add)));
        return loot;
    }
    @Override public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
}
