package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.neoforge.common.ItemAbility;

/** neoforge:can_item_perform_ability: the tool used can perform an item ability (e.g. knife_dig). */
public class CanItemPerformAbility implements LootItemCondition {
    public static MapCodec<CanItemPerformAbility> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ItemAbility.CODEC.fieldOf("ability").forGetter(c -> c.ability)).apply(i, CanItemPerformAbility::new));
    public static final LootItemConditionType LOOT_CONDITION_TYPE = new LootItemConditionType(CODEC);
    final ItemAbility ability;
    public CanItemPerformAbility(ItemAbility ability) { this.ability = ability; }
    @Override public LootItemConditionType getType() { return LOOT_CONDITION_TYPE; }
    @Override public Set<LootContextParam<?>> getReferencedContextParams() { return Set.of(LootContextParams.TOOL); }
    @Override public boolean test(LootContext ctx) {
        ItemStack s = ctx.getParamOrNull(LootContextParams.TOOL);
        return s != null && dev.keystone.compat.neoforge.Patched.canPerformAction(s, ability);
    }
    public static LootItemCondition.Builder canItemPerformAbility(ItemAbility a) { return () -> new CanItemPerformAbility(a); }
}
