package net.neoforged.neoforge.common.loot;

import com.mojang.datafixers.Products;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** NeoForge 26.x base class for global loot modifiers: an optional loot condition ("condition") and a priority. */
public abstract class LootModifier implements IGlobalLootModifier {
    protected final Optional<Holder<LootItemCondition>> condition;
    protected final int priority;

    protected static <T extends LootModifier> Products.P2<RecordCodecBuilder.Mu<T>, Optional<Holder<LootItemCondition>>, Integer> codecStart(RecordCodecBuilder.Instance<T> instance) {
        return instance.group(LootItemCondition.CODEC.optionalFieldOf("condition").forGetter(lm -> lm.condition),
                Codec.INT.optionalFieldOf("priority", DEFAULT_PRIORITY).forGetter(lm -> lm.priority));
    }

    protected LootModifier(Optional<Holder<LootItemCondition>> condition, int priority) { this.condition = condition; this.priority = priority; }

    @Override public final ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (condition.isPresent() && !condition.get().value().test(context)) return generatedLoot;
        return doApply(generatedLoot, context);
    }
    @Override public int priority() { return priority; }
    protected abstract ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context);
}
